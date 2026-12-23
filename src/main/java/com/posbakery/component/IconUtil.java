package com.posbakery.component;

import com.formdev.flatlaf.extras.FlatSVGIcon;
import javax.swing.Icon;

public final class IconUtil {
    private IconUtil() {
    }

    public static Icon svg(String name, int size) {
        return new FlatSVGIcon("icons/" + name + ".svg", size, size);
    }
}
