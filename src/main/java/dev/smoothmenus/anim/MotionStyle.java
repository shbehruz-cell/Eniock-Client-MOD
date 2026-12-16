package dev.smoothmenus.anim;

/** How a menu moves while it opens. */
public enum MotionStyle {
    NONE("none"),
    SLIDE_UP("slide_up"),
    SLIDE_DOWN("slide_down"),
    SLIDE_LEFT("slide_left"),
    SLIDE_RIGHT("slide_right"),
    ZOOM_IN("zoom_in"),
    ZOOM_OUT("zoom_out");

    public final String key;

    MotionStyle(String key) {
        this.key = key;
    }
}
