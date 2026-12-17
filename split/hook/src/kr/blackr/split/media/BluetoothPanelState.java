package kr.blackr.split.media;

import android.graphics.Bitmap;
import java.lang.reflect.Field;
import splitmedia.MediaSnapshot;

/** Reads the stock panel's current track on its UI thread, including on first selection. */
final class BluetoothPanelState {
    private final Field home, view, title, artist, playback, position, duration, artwork;

    BluetoothPanelState(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> host = Class.forName("com.mobis.splitscreen.right.SplitScreenHome", false, loader);
        Class<?> panel = Class.forName("com.mobis.splitscreen.right.v.a", false, loader);
        home = field(host, "nG", host);
        view = field(host, "oI", panel);
        title = field(panel, "mSongName", String.class);
        artist = field(panel, "mArtist", String.class);
        playback = field(panel, "wO", int.class);
        position = field(panel, "wJ", long.class);
        duration = field(panel, "wK", long.class);
        artwork = field(panel, "vV", Bitmap.class);
    }

    private static Field field(Class<?> owner, String name, Class<?> type) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        if (field.getType() != type) throw new NoSuchFieldException(name);
        field.setAccessible(true);
        return field;
    }

    void read(BluetoothMediaController.Listener listener, String callbackTitle) throws IllegalAccessException {
        Object host = home.get(null);
        Object panel = host == null ? null : view.get(host);
        if (panel == null) return;
        String song = (String) title.get(panel);
        if (song == null || song.trim().isEmpty() || (callbackTitle != null && !callbackTitle.equals(song))) return;
        int play = playback.getInt(panel);
        MediaSnapshot state = new MediaSnapshot(54, song, (String) artist.get(panel),
                play == 1 ? MediaSnapshot.Playback.PLAYING : play == 0 ? MediaSnapshot.Playback.PAUSED : MediaSnapshot.Playback.UNKNOWN,
                position.getLong(panel), duration.getLong(panel), 0);
        listener.onMedia(state);
        Bitmap image = (Bitmap) artwork.get(panel);
        if (image != null && !image.isRecycled() && image.getWidth() <= 2048 && image.getHeight() <= 2048)
            listener.onBluetoothArtwork(state.title, image);
    }
}
