package com.emanuel5014.trainable.ui.util

import com.emanuel5014.trainable.platform.IosAppLocale
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.dateWithTimeIntervalSince1970

actual fun formatShortTime(timestampMillis: Long): String {
    val formatter = NSDateFormatter()
    formatter.dateStyle = NSDateFormatterNoStyle
    formatter.timeStyle = NSDateFormatterShortStyle
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(timestampMillis / 1000.0))
}

actual fun formatDayMonth(timestampMillis: Long): String {
    val formatter = NSDateFormatter().apply { locale = IosAppLocale.formattingLocale() }
    formatter.dateFormat = "dd MMM"
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(timestampMillis / 1000.0))
}
