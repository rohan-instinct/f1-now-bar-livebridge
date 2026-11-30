package dev.instinct.f1nowbar;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;

import com.appsfolder.livebridge.R;

/**
 * Builds the plain source notification. LiveBridge's converter (same app) turns it into the Live Update.
 * Deliberately no promotion request, no ProgressStyle, no short critical text, no colorize: the converter adds
 * those, and a source that already carries the promoted flag is skipped by it.
 * Progress is carried as standard EXTRA_PROGRESS / EXTRA_PROGRESS_MAX, which the converter reads.
 */
final class F1Notifier {
    private F1Notifier() {}

    static Notification build(Context ctx, String channelId, Snapshot s, String note, boolean ongoing,
                              PendingIntent open, PendingIntent stop) {
        String body = s.text();
        if (note != null && !note.isEmpty()) body = body + " \u00B7 " + note;
        Notification.Builder b = new Notification.Builder(ctx, channelId)
                .setSmallIcon(R.drawable.ic_stat_liveupdate)
                .setContentTitle(s.title())
                .setContentText(body)
                .setColor(s.flag.color)
                .setOngoing(ongoing)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setCategory(Notification.CATEGORY_STATUS)
                .setContentIntent(open);
        if (ongoing && stop != null) b.addAction(new Notification.Action.Builder(null, "Stop", stop).build());
        if (s.totalLaps > 0 && s.lap > 0) b.setProgress(s.totalLaps, Math.min(s.lap, s.totalLaps), false);
        return b.build();
    }
}
