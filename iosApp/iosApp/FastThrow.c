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
// Where the system has no public way to prepare the exception (before LLVM 18's __cxa_init_primary_exception)
// nothing changes: the system's __cxa_throw is called as before. Exceptions thrown by the system itself (Objective-C's,
// a rethrow) still start there and come through _Unwind_Resume here, which carries on from the frame it is called in.

#include <dlfcn.h>
#include <libunwind.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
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
            if (&unw_resume_with_frames_walked != NULL) unw_resume_with_frames_walked(cursor, walked);
            else unw_resume(cursor);
            return _URC_FATAL_PHASE2_ERROR;
        }
        if (answer != _URC_CONTINUE_UNWIND || handler_frame) return _URC_FATAL_PHASE2_ERROR;
    }
}

// Inside __cxa_throw itself, not a function of its own: every frame the unwinder goes through is one more question
// to dyld, and it goes through them twice
#define RAISE(exception)                                                        \
    do {                                                                        \
        unw_context_t context;                                                  \
        unw_cursor_t cursor;                                                    \
        unw_getcontext(&context);                                               \
        (exception)->private_1 = 0; /* not a forced unwind: _Unwind_Resume reads it */ \
        if (find_handler(&context, &cursor, (exception)) == _URC_NO_REASON)     \
            run_to_handler(&context, &cursor, (exception));                     \
    } while (0)

__attribute__((noreturn)) void __cxa_throw(void *thrown, void *type, void (*destructor)(void *)) {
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
