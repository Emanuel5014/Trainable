package com.emanuel5014.trainable.music

import android.service.notification.NotificationListenerService

/**
 * Android tells what is playing only to an app allowed to read the notifications, which needs a service of this kind. It
 * does nothing: the manifest asks for no notification at all, and none is read here.
 */
class MusicListenerService : NotificationListenerService()
