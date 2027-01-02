// Exceptions thrown from inside the app instead of from the system's libraries.
//
// Kotlin stops a coroutine with an exception, thrown again for every function the coroutine was waiting in: a screen
// that closes throws thousands of them in one go, and the screen stood still for a tenth of a second at the end of
// every transition. Most of the cost of each was not the exception: to walk the stack the unwinder asks dyld which
// image every frame belongs to, and for the frames of the system's own __cxa_throw and _Unwind_RaiseException dyld
// goes through the shared cache, twice per throw.
//
// Here the same two functions are the app's own: the linker binds Kotlin's calls to them, so every frame the unwinder
// goes through belongs to the app, which dyld finds at once. They do what libc++abi's and libunwind's do (LLVM's
// cxa_exception.cpp and UnwindLevel1.c) with the system's own stepping, personality and catching: only where the
// first frames live changes. Measured on an iPad Air M2 (IosFrameProbe's throwbench): 500 coroutines four functions
// deep end in 95 ms instead of 240.
//
// The second step (arm64): the app walks its own stack. Even with every frame in the app, the system's unwinder
// asks dyld which image an address belongs to about ten times per throw, and on an iPhone 17 nine tenths of a throw
// were those questions: a screen change throws one to three thousand times. The app's own code is described by two
// tables the linker leaves in the app (__unwind_info: where each function keeps the registers it saved and which
// catch table it has; the catch table says where to land), so for the plain case - frame-pointer functions of the
// app's up to a catch that takes everything, which is every Kotlin catch - the walk reads them directly and jumps to
// the landing place with the registers put back, without the system. Anything else (a frame outside the app, a
// catch by type, a frame with something of its own to run first, a function described in another way) is left to
// the walk through the system's unwinder, exactly as before: on a tour of the app no throw was one of these.
// It is not trusted blindly: the first throws go through the system's unwinder and the app's walk is compared with
// it (the catch chosen, the landing place, every register put back, the fields the catch reads from the
// exception). Only after sixteen that agree the app's walk takes over, one throw in a thousand is still compared,
// and one that differs turns it off until the app is closed.
// TRAINABLE_OWN_UNWIND=off in the environment never uses it.
//
// Where the system has no public way to prepare the exception (before LLVM 18's __cxa_init_primary_exception)
// nothing changes: the system's __cxa_throw is called as before. Exceptions thrown by the system itself (Objective-C's,
// a rethrow) still start there and come through _Unwind_Resume here, which carries on from the frame it is called in.

#include <dlfcn.h>
#include <libunwind.h>
#include <mach-o/getsect.h>
#include <mach-o/loader.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <unwind.h>

struct cxa_eh_globals {
    void *caughtExceptions;
    unsigned int uncaughtExceptions;
};

extern struct cxa_eh_globals *__cxa_get_globals(void);
extern void *__cxa_begin_catch(void *);
extern void __cxa_increment_exception_refcount(void *);
extern void *__cxa_init_primary_exception(void *, void *, void (*)(void *)) __attribute__((weak_import));
extern void _ZSt9terminatev(void) __attribute__((noreturn)); // std::terminate()
// Where the system counts the frames it left behind, it wants the count when it jumps to the handler
extern int unw_resume_with_frames_walked(unw_cursor_t *, unsigned) __attribute__((weak_import));

// TRAINABLE_SYSTEM_THROW in the environment leaves everything to the system, to compare the two on one build
static int use_system(void) {
    static int answer; // 0 not asked yet, 1 the app's, 2 the system's
    if (!answer) answer = (&__cxa_init_primary_exception == NULL || getenv("TRAINABLE_SYSTEM_THROW")) ? 2 : 1;
    return answer == 2;
}

typedef _Unwind_Reason_Code (*personality_fn)(int, _Unwind_Action, uint64_t, struct _Unwind_Exception *,
                                              struct _Unwind_Context *);

#if defined(__arm64__) && defined(__LP64__) && !defined(__arm64e__)
#define OWN_WALK 1

// ---- The app's own walk ----

// One frame's registers: the ones a function must give back as it found them, and where the frame is. The two
// entry points below fill it in this order.
struct regs {
    uint64_t x[10];           // x19..x28
    uint64_t fp, pc, sp, spare;
    double d[8];              // d8..d15
    uint64_t arg[3], spare2;  // what the entry point was called with
};
_Static_assert(sizeof(struct regs) == 0xD0 && offsetof(struct regs, fp) == 0x50 && offsetof(struct regs, sp) == 0x60 &&
               offsetof(struct regs, d) == 0x70 && offsetof(struct regs, arg) == 0xB0, "the entry points write by offset");

// Where a frame catches: the place to land, and what libc++abi's personality would have noted for the catch
struct pad {
    uintptr_t landing;
    const uint8_t *action;
    int64_t selector;
};

struct found {
    struct regs handler;      // the frame that catches
    struct pad pad;
    const uint8_t *table;     // its catch table
};

enum { LEARNING, TRUSTED, NEVER };
static _Atomic int mode = LEARNING;
static _Atomic long agreed, ownThrows, counted, leftToSystem;

// The image the throws come from: its address range and its tables
static struct {
    uintptr_t base, end;
    const uint8_t *unwind;
    uintptr_t personality;    // the only one understood: C++'s, which Kotlin's code uses too
} image;
static uintptr_t firstPc;
static pthread_once_t imageOnce = PTHREAD_ONCE_INIT;

extern int __gxx_personality_v0(int, _Unwind_Action, uint64_t, struct _Unwind_Exception *, struct _Unwind_Context *);

static void *tell(void *unused) {
    char path[1024];
    snprintf(path, sizeof path, "%s/throw-stats.txt", getenv("TMPDIR") ? getenv("TMPDIR") : "/tmp");
    for (;;) {
        sleep(1);
        FILE *file = fopen(path, "w");
        if (!file) continue;
        fprintf(file, "own %ld agreed-with-system %ld not-plain %ld mode %s\n", atomic_load(&ownThrows),
                atomic_load(&agreed), atomic_load(&leftToSystem),
                mode == TRUSTED ? "trusted" : mode == NEVER ? "never" : "learning");
        fclose(file);
    }
    return NULL;
}

static void findImage(void) {
    Dl_info info;
    unsigned long size = 0;
    if (getenv("TRAINABLE_OWN_UNWIND") && !strcmp(getenv("TRAINABLE_OWN_UNWIND"), "off")) atomic_store(&mode, NEVER);
    if (getenv("TRAINABLE_THROW_STATS")) {
        pthread_t thread;
        pthread_create(&thread, NULL, tell, NULL);
    }
    if (!dladdr((void *)firstPc, &info) || !info.dli_fbase) { atomic_store(&mode, NEVER); return; }
    const struct mach_header_64 *header = (const struct mach_header_64 *)info.dli_fbase;
    const uint8_t *text = getsegmentdata(header, "__TEXT", &size);
    unsigned long textSize = size;
    const uint8_t *unwind = getsectiondata(header, "__TEXT", "__unwind_info", &size);
    // Version 1 is the only layout there has ever been
    if (!text || (uintptr_t)text != (uintptr_t)header || !unwind || size < 28 || *(const uint32_t *)unwind != 1) {
        atomic_store(&mode, NEVER);
        return;
    }
    image.unwind = unwind;
    image.personality = (uintptr_t)&__gxx_personality_v0;
    image.base = (uintptr_t)header;
    image.end = image.base + textSize;
}

// The function an address is in: where it starts, how it saved the registers (the linker's "compact unwind
// encoding"), its catch table and personality if it has them. The layout is compact_unwind_encoding.h's.
static int lookup(uintptr_t pc, uintptr_t *start, uint32_t *encodingOut, const uint8_t **table, uintptr_t *personality) {
    if (pc < image.base || pc >= image.end) return 0;
    const uint8_t *section = image.unwind;
    const uint32_t *head = (const uint32_t *)section; // version, common encodings at/count, personalities at/count, index at/count
    uint32_t target = (uint32_t)(pc - image.base);
    uint32_t count = head[6];
    if (count < 2) return 0;
    const uint32_t *top = (const uint32_t *)(section + head[5]); // function offset, page at, catch tables at
    uint32_t low = 0, high = count;
    while (high - low > 1) {
        uint32_t mid = (low + high) / 2;
        if (top[mid * 3] <= target) low = mid; else high = mid;
    }
    if (top[low * 3] > target || low + 1 >= count || top[low * 3 + 1] == 0) return 0;
    uint32_t pageBase = top[low * 3];
    const uint8_t *page = section + top[low * 3 + 1];
    const uint16_t *pageHead = (const uint16_t *)(page + 4); // entries at, count (, encodings at, count)
    uint32_t entries = pageHead[1], function, encoding;
    if (entries == 0) return 0;
    uint32_t first = 0, last = entries;
    if (*(const uint32_t *)page == 3) { // compressed: 24 bits of offset from the page's first function, 8 of encoding index
        const uint32_t *entry = (const uint32_t *)(page + pageHead[0]);
        uint32_t within = target - pageBase;
        while (last - first > 1) {
            uint32_t mid = (first + last) / 2;
            if ((entry[mid] & 0xFFFFFF) <= within) first = mid; else last = mid;
        }
        if ((entry[first] & 0xFFFFFF) > within) return 0;
        function = pageBase + (entry[first] & 0xFFFFFF);
        uint32_t index = entry[first] >> 24;
        if (index < head[2]) encoding = ((const uint32_t *)(section + head[1]))[index];
        else if (index - head[2] < pageHead[3]) encoding = ((const uint32_t *)(page + pageHead[2]))[index - head[2]];
        else return 0;
    } else if (*(const uint32_t *)page == 2) { // regular: offset and encoding, 32 bits each
        const uint32_t *entry = (const uint32_t *)(page + pageHead[0]);
        while (last - first > 1) {
            uint32_t mid = (first + last) / 2;
            if (entry[mid * 2] <= target) first = mid; else last = mid;
        }
        if (entry[first * 2] > target) return 0;
        function = entry[first * 2];
        encoding = entry[first * 2 + 1];
    } else return 0;
    *start = image.base + function;
    *encodingOut = encoding;
    *table = NULL;
    *personality = 0;
    if (encoding & 0x40000000) { // has a catch table: listed by function, sorted
        const uint32_t *list = (const uint32_t *)(section + top[low * 3 + 2]);
        uint32_t from = 0, to = (top[(low + 1) * 3 + 2] - top[low * 3 + 2]) / 8;
        while (from < to) {
            uint32_t mid = (from + to) / 2;
            if (list[mid * 2] == function) { *table = (const uint8_t *)(image.base + list[mid * 2 + 1]); break; }
            if (list[mid * 2] < function) from = mid + 1; else to = mid;
        }
        if (!*table) return 0;
    }
    uint32_t which = (encoding >> 28) & 3;
    if (which) {
        if (which > head[4]) return 0;
        *personality = *(const uintptr_t *)(image.base + ((const uint32_t *)(section + head[3]))[which - 1]);
    }
    return 1;
}

static uint64_t uleb(const uint8_t **at) {
    uint64_t value = 0;
    for (int shift = 0; shift < 64; shift += 7) {
        uint8_t byte = *(*at)++;
        value |= (uint64_t)(byte & 0x7F) << shift;
        if (!(byte & 0x80)) break;
    }
    return value;
}

static int64_t sleb(const uint8_t **at) {
    int64_t value = 0;
    int shift = 0;
    uint8_t byte;
    do {
        byte = *(*at)++;
        value |= (int64_t)(byte & 0x7F) << shift;
        shift += 7;
    } while ((byte & 0x80) && shift < 64);
    if ((byte & 0x40) && shift < 64) value |= -((int64_t)1 << shift);
    return value;
}

enum { NOTHING, CLEANUP, HANDLER, UNSURE };

// What a frame does with an exception passing at this place: its catch table, read as libc++abi's personality reads
// it (cxa_personality.cpp, scan_eh_tab). Kotlin's catches take everything and choose by type afterwards, in Kotlin;
// a catch by C++ type is left to the system.
static int scan(const uint8_t *table, uintptr_t start, uintptr_t place, struct pad *pad) {
    const uint8_t *at = table;
    if (*at++ != 0xFF) return UNSURE; // landing places counted from somewhere else than the function's start
    uint8_t typeEncoding = *at++;
    const uint8_t *types = NULL;
    if (typeEncoding != 0xFF) {
        uint64_t offset = uleb(&at);
        types = at + offset;
    }
    uint8_t siteEncoding = *at++;
    if (siteEncoding != 0x01 && siteEncoding != 0x03) return UNSURE; // uleb128 or 4 bytes
    uint64_t length = uleb(&at);
    const uint8_t *end = at + length;
    uint64_t offset = place - start;
    while (at < end) {
        uint64_t from, size, landing;
        if (siteEncoding == 0x01) {
            from = uleb(&at); size = uleb(&at); landing = uleb(&at);
        } else {
            uint32_t three[3];
            memcpy(three, at, 12);
            at += 12;
            from = three[0]; size = three[1]; landing = three[2];
        }
        uint64_t action = uleb(&at);
        if (offset < from) return UNSURE; // no entry for this place: the system ends the program there
        if (offset >= from + size) continue;
        if (landing == 0) return NOTHING;
        pad->landing = start + landing;
        pad->action = NULL;
        pad->selector = 0;
        if (action == 0) return CLEANUP;
        const uint8_t *entry = end + (action - 1);
        int cleanup = 0;
        for (int guard = 0; guard < 64; guard++) {
            const uint8_t *record = entry;
            int64_t type = sleb(&entry);
            if (type > 0) {
                int width = (typeEncoding & 0x0F) == 0x03 || (typeEncoding & 0x0F) == 0x0B ? 4
                          : (typeEncoding & 0x0F) == 0x00 || (typeEncoding & 0x0F) == 0x04 || (typeEncoding & 0x0F) == 0x0C ? 8 : 0;
                if (!types || !width) return UNSURE;
                uint64_t named = 0;
                memcpy(&named, types - type * width, width);
                if (named != 0) return UNSURE; // a catch by type
                pad->action = record;
                pad->selector = type;
                return HANDLER;
            }
            if (type < 0) return UNSURE; // an exception specification
            cleanup = 1;
            const uint8_t *next = entry;
            int64_t step = sleb(&next);
            if (step == 0) return cleanup ? CLEANUP : NOTHING;
            entry += step;
        }
        return UNSURE;
    }
    return UNSURE;
}

// From the frame that threw to the one that catches. Reads only; 0 when anything on the way is not the plain case.
static int walk(const struct regs *from, struct found *out) {
    struct regs frame = *from;
    uintptr_t low = (uintptr_t)&frame, high = (uintptr_t)pthread_get_stackaddr_np(pthread_self());
    for (int depth = 0; depth < 200; depth++) {
        uintptr_t start, personality;
        uint32_t encoding;
        const uint8_t *table;
        // One before the return address: the call itself, which may be the function's last instruction
        if (!lookup(frame.pc - 1, &start, &encoding, &table, &personality)) return 0;
        if (personality) {
            if (personality != image.personality) return 0;
            if (table) {
                struct pad pad;
                int kind = scan(table, start, frame.pc - 1, &pad);
                if (kind == HANDLER) {
                    out->handler = frame;
                    out->pad = pad;
                    out->table = table;
                    return 1;
                }
                if (kind != NOTHING) return 0; // a cleanup to run first, or not understood
            }
        }
        // The caller's registers. Only "frame" functions: fp and lr at fp, the saved pairs below them, in this order.
        if ((encoding & 0x0F000000) != 0x04000000) return 0;
        uintptr_t fp = frame.fp;
        if (fp < low + 18 * 8 || fp + 16 > high || (fp & 7)) return 0;
        const uint64_t *saved = (const uint64_t *)fp;
        int slot = 1;
        for (int pair = 0; pair < 5; pair++) {
            if (!(encoding & (1u << pair))) continue;
            frame.x[pair * 2] = saved[-slot];
            frame.x[pair * 2 + 1] = saved[-slot - 1];
            slot += 2;
        }
        for (int pair = 0; pair < 4; pair++) {
            if (!(encoding & (0x100u << pair))) continue;
            memcpy(&frame.d[pair * 2], &saved[-slot], 8);
            memcpy(&frame.d[pair * 2 + 1], &saved[-slot - 1], 8);
            slot += 2;
        }
        frame.sp = fp + 16;
        frame.pc = saved[1];
        frame.fp = saved[0];
        if (frame.fp <= fp || !frame.pc) return 0;
    }
    return 0;
}

// Into a frame at its landing place, with its registers as they were and the two values a landing place expects
__attribute__((naked, noreturn)) static void land(const struct regs *frame, uintptr_t exception, uintptr_t selector, uintptr_t landing) {
    __asm__("ldp x19, x20, [x0, #0x00]\n"
            "ldp x21, x22, [x0, #0x10]\n"
            "ldp x23, x24, [x0, #0x20]\n"
            "ldp x25, x26, [x0, #0x30]\n"
            "ldp x27, x28, [x0, #0x40]\n"
            "ldp d8, d9, [x0, #0x70]\n"
            "ldp d10, d11, [x0, #0x80]\n"
            "ldp d12, d13, [x0, #0x90]\n"
            "ldp d14, d15, [x0, #0xA0]\n"
            "ldr x29, [x0, #0x50]\n"
            "ldr x9, [x0, #0x60]\n"
            "mov x10, x3\n"
            "mov x0, x1\n"
            "mov x1, x2\n"
            "mov sp, x9\n" // last: the registers were read from below it
            "br x10\n");
}

// What the app's walk found for the throw being compared, kept for the system's walk to check
static _Thread_local struct {
    int armed, landing;
    struct found found;
} expected;

static void differs(void) {
    if (atomic_exchange(&mode, NEVER) != NEVER)
        fprintf(stderr, "FastThrow: the app's own walk and the system's differ, the system's is used from here on\n");
}

// After the system's search: the same catch, the same registers, the same notes in the exception?
static void compareSearch(struct _Unwind_Exception *exception, unw_cursor_t *cursor) {
    if (!expected.armed) return;
    expected.armed = 0;
    const struct found *found = &expected.found;
    const uint64_t *notes = (const uint64_t *)exception; // libc++abi's fields just before the unwinder's
    unw_word_t value = 0;
    int same = notes[-1] == (uint64_t)(exception + 1) && notes[-2] == found->pad.landing && notes[-3] == (uint64_t)found->table &&
               notes[-4] == (uint64_t)found->pad.action && ((const int32_t *)exception)[-9] == (int32_t)found->pad.selector &&
               exception->private_2 == found->handler.sp;
    for (int i = 0; same && i < 10; i++) same = unw_get_reg(cursor, UNW_ARM64_X19 + i, &value) == UNW_ESUCCESS && value == found->handler.x[i];
    if (same) same = unw_get_reg(cursor, UNW_ARM64_FP, &value) == UNW_ESUCCESS && value == found->handler.fp;
    if (same) same = unw_get_reg(cursor, UNW_REG_IP, &value) == UNW_ESUCCESS && value == found->handler.pc;
    for (int i = 0; same && i < 8; i++) {
        unw_fpreg_t number = 0;
        same = unw_get_fpreg(cursor, UNW_ARM64_D8 + i, &number) == UNW_ESUCCESS && !memcmp(&number, &found->handler.d[i], 8);
    }
    if (same) expected.landing = 1; else differs();
}

// When the system's walk is about to jump: the same place, the same frame, the same two values?
static void compareLanding(struct _Unwind_Exception *exception, unw_cursor_t *cursor) {
    if (!expected.landing) return;
    expected.landing = 0;
    const struct found *found = &expected.found;
    unw_word_t ip = 0, sp = 0, x0 = 0, x1 = 0;
    unw_get_reg(cursor, UNW_REG_IP, &ip);
    unw_get_reg(cursor, UNW_REG_SP, &sp);
    unw_get_reg(cursor, UNW_ARM64_X0, &x0);
    unw_get_reg(cursor, UNW_ARM64_X1, &x1);
    if (ip != found->pad.landing || sp != found->handler.sp || x1 != (unw_word_t)found->pad.selector || x0 != (unw_word_t)exception) {
        differs();
        return;
    }
    int learning = LEARNING;
    if (atomic_fetch_add(&agreed, 1) + 1 >= 16) atomic_compare_exchange_strong(&mode, &learning, TRUSTED);
}
#endif

// The search: the first frame with a handler for this exception; its stack pointer is kept for the second pass.
static _Unwind_Reason_Code find_handler(unw_context_t *context, unw_cursor_t *cursor, struct _Unwind_Exception *exception) {
    memset(cursor, 0, sizeof *cursor);
    unw_init_local(cursor, context);
    for (;;) {
        int step = unw_step(cursor);
        if (step == 0) return _URC_END_OF_STACK;
        if (step < 0) return _URC_FATAL_PHASE1_ERROR;
        unw_proc_info_t frame;
        if (unw_get_proc_info(cursor, &frame) != UNW_ESUCCESS) return _URC_FATAL_PHASE1_ERROR;
        if (frame.handler == 0) continue;
        _Unwind_Reason_Code answer = ((personality_fn)(uintptr_t)frame.handler)(
            1, _UA_SEARCH_PHASE, exception->exception_class, exception, (struct _Unwind_Context *)cursor);
        if (answer == _URC_HANDLER_FOUND) {
            unw_word_t sp;
            unw_get_reg(cursor, UNW_REG_SP, &sp);
            exception->private_2 = (uintptr_t)sp;
            return _URC_NO_REASON;
        }
        if (answer != _URC_CONTINUE_UNWIND) return _URC_FATAL_PHASE1_ERROR;
    }
}

// The cleanup: every frame up to the handler's runs what it must, then control goes to the handler. Comes back only
// on an error; a frame's cleanup that ends in _Unwind_Resume starts this again from there.
static _Unwind_Reason_Code run_to_handler(unw_context_t *context, unw_cursor_t *cursor, struct _Unwind_Exception *exception) {
    // Zeroed first: a system that keeps that count in the cursor and is not told it must read none, not what was
    // on the stack (the jump would spin on it)
    memset(cursor, 0, sizeof *cursor);
    unw_init_local(cursor, context);
    unsigned walked = 1;
    for (;;) {
        int step = unw_step(cursor);
        if (step == 0) return _URC_END_OF_STACK;
        if (step < 0) return _URC_FATAL_PHASE2_ERROR;
        unw_word_t sp;
        unw_proc_info_t frame;
        unw_get_reg(cursor, UNW_REG_SP, &sp);
        if (unw_get_proc_info(cursor, &frame) != UNW_ESUCCESS) return _URC_FATAL_PHASE2_ERROR;
        walked++;
        if (frame.handler == 0) continue;
        int handler_frame = sp == exception->private_2;
        _Unwind_Action action = handler_frame ? (_Unwind_Action)(_UA_CLEANUP_PHASE | _UA_HANDLER_FRAME) : _UA_CLEANUP_PHASE;
        _Unwind_Reason_Code answer = ((personality_fn)(uintptr_t)frame.handler)(
            1, action, exception->exception_class, exception, (struct _Unwind_Context *)cursor);
        if (answer == _URC_INSTALL_CONTEXT) {
#ifdef OWN_WALK
            compareLanding(exception, cursor);
#endif
            if (&unw_resume_with_frames_walked != NULL) unw_resume_with_frames_walked(cursor, walked);
            else unw_resume(cursor);
            return _URC_FATAL_PHASE2_ERROR;
        }
        if (answer != _URC_CONTINUE_UNWIND || handler_frame) return _URC_FATAL_PHASE2_ERROR;
    }
}

#ifdef OWN_WALK
#define COMPARE_SEARCH(exception, cursor) compareSearch(exception, cursor)
// The system's walk is what the entry point at the end of the file falls back on
#define THROW_WITH_SYSTEM_WALK __attribute__((used, visibility("hidden"))) trainable_throw_with_system_walk
#else
#define COMPARE_SEARCH(exception, cursor)
#define THROW_WITH_SYSTEM_WALK __cxa_throw
#endif

// Inside the throwing function itself, not a function of its own: every frame the unwinder goes through is one more question
// to dyld, and it goes through them twice
#define RAISE(exception)                                                        \
    do {                                                                        \
        unw_context_t context;                                                  \
        unw_cursor_t cursor;                                                    \
        unw_getcontext(&context);                                               \
        (exception)->private_1 = 0; /* not a forced unwind: _Unwind_Resume reads it */ \
        if (find_handler(&context, &cursor, (exception)) == _URC_NO_REASON) {   \
            COMPARE_SEARCH((exception), &cursor);                               \
            run_to_handler(&context, &cursor, (exception));                     \
        }                                                                       \
    } while (0)

__attribute__((noreturn)) void THROW_WITH_SYSTEM_WALK(void *thrown, void *type, void (*destructor)(void *)) {
    if (use_system()) {
        static void (*system_throw)(void *, void *, void (*)(void *));
        if (!system_throw) system_throw = (void (*)(void *, void *, void (*)(void *)))dlsym(RTLD_NEXT, "__cxa_throw");
        system_throw(thrown, type, destructor);
        abort();
    }
    __cxa_get_globals()->uncaughtExceptions += 1;
    __cxa_init_primary_exception(thrown, type, destructor);
    __cxa_increment_exception_refcount(thrown); // the one reference a thrown exception starts with
    // The unwinder's part of the exception is the last thing before the thrown object
    struct _Unwind_Exception *exception = (struct _Unwind_Exception *)thrown - 1;
    RAISE(exception);
    // Only when nothing catches it
    __cxa_begin_catch(exception);
    _ZSt9terminatev();
}

__attribute__((noreturn)) void _Unwind_Resume(struct _Unwind_Exception *exception) {
    if (exception->private_1 != 0 || use_system()) {
        // A forced unwind (a thread being ended) is the system's own
        static void (*system_resume)(struct _Unwind_Exception *);
        if (!system_resume) system_resume = (void (*)(struct _Unwind_Exception *))dlsym(RTLD_NEXT, "_Unwind_Resume");
        system_resume(exception);
        abort();
    }
    unw_context_t context;
    unw_cursor_t cursor;
    unw_getcontext(&context);
    run_to_handler(&context, &cursor, exception);
    abort();
}

#ifdef OWN_WALK
// A throw with the app's own walk. Comes back with 0, having changed nothing, when the system's must do it.
__attribute__((used, visibility("hidden")))
int trainable_throw_with_own_walk(void *thrown, void *type, void (*destructor)(void *), const struct regs *caller) {
    if (use_system()) return 0;
    if (!firstPc) firstPc = caller->pc; // the image the first throw comes from is the one whose tables are read
    pthread_once(&imageOnce, findImage);
    int state = atomic_load_explicit(&mode, memory_order_relaxed);
    if (state == NEVER) return 0;
    struct found found;
    int plain = walk(caller, &found);
    if (!plain) {
        expected.armed = expected.landing = 0;
        atomic_fetch_add_explicit(&leftToSystem, 1, memory_order_relaxed);
        return 0;
    }
    // While learning, and for one throw in a thousand afterwards, the system's walk does it and is compared
    if (state == LEARNING || (atomic_fetch_add_explicit(&counted, 1, memory_order_relaxed) & 1023) == 1023) {
        expected.landing = 0;
        expected.armed = 1;
        expected.found = found;
        return 0;
    }
    __cxa_get_globals()->uncaughtExceptions += 1;
    __cxa_init_primary_exception(thrown, type, destructor);
    __cxa_increment_exception_refcount(thrown);
    struct _Unwind_Exception *exception = (struct _Unwind_Exception *)thrown - 1;
    // What libc++abi's personality notes at the end of its search, for the catch and for a system walk later on
    uint64_t *notes = (uint64_t *)exception;
    notes[-1] = (uint64_t)thrown;                  // adjustedPtr: what the catch receives
    notes[-2] = found.pad.landing;                 // catchTemp
    notes[-3] = (uint64_t)found.table;             // languageSpecificData
    notes[-4] = (uint64_t)found.pad.action;        // actionRecord
    ((int32_t *)exception)[-9] = (int32_t)found.pad.selector; // handlerSwitchValue
    exception->private_1 = 0;
    exception->private_2 = found.handler.sp;
    atomic_fetch_add_explicit(&ownThrows, 1, memory_order_relaxed);
    land(&found.handler, (uintptr_t)exception, (uintptr_t)found.pad.selector, found.pad.landing);
}

// The entry point. It keeps the caller's registers as they are at the call (a C function would already have changed
// some), tries the app's own walk, and if that comes back goes on to the system's as if called directly.
__attribute__((naked, noreturn)) void __cxa_throw(void *thrown, void *type, void (*destructor)(void *)) {
    __asm__("sub sp, sp, #0xD0\n"
            "stp x19, x20, [sp, #0x00]\n"
            "stp x21, x22, [sp, #0x10]\n"
            "stp x23, x24, [sp, #0x20]\n"
            "stp x25, x26, [sp, #0x30]\n"
            "stp x27, x28, [sp, #0x40]\n"
            "stp x29, x30, [sp, #0x50]\n"
            "add x9, sp, #0xD0\n"
            "str x9, [sp, #0x60]\n"
            "stp d8, d9, [sp, #0x70]\n"
            "stp d10, d11, [sp, #0x80]\n"
            "stp d12, d13, [sp, #0x90]\n"
            "stp d14, d15, [sp, #0xA0]\n"
            "stp x0, x1, [sp, #0xB0]\n"
            "str x2, [sp, #0xC0]\n"
            "mov x3, sp\n"
            "bl _trainable_throw_with_own_walk\n"
            "ldp x0, x1, [sp, #0xB0]\n"
            "ldr x2, [sp, #0xC0]\n"
            "ldp x29, x30, [sp, #0x50]\n"
            "add sp, sp, #0xD0\n"
            "b _trainable_throw_with_system_walk\n");
}
#endif
