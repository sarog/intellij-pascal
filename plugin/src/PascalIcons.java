package com.siberika.idea.pascal;

import com.intellij.openapi.util.IconLoader;

import javax.swing.*;

public interface PascalIcons {

    String PATH = "/icons/";

    Icon GENERAL = IconLoader.findIcon(PATH + "pascal_16x16.png", PascalIcons.class);
    Icon MODULE  = GENERAL;
    Icon UNIT = IconLoader.findIcon(PATH + "unit.png", PascalIcons.class);
    Icon PROGRAM = IconLoader.findIcon(PATH + "nprogram.png", PascalIcons.class);
    Icon INCLUDE = IconLoader.findIcon(PATH + "ninclude.png", PascalIcons.class);
    Icon COMPILED = IconLoader.findIcon(PATH + "compiled.png", PascalIcons.class);

    Icon FILE_PROGRAM = IconLoader.findIcon(PATH + "program.png", PascalIcons.class);
    Icon FILE_LIBRARY = IconLoader.findIcon(PATH + "library.png", PascalIcons.class);
    Icon FILE_INCLUDE = IconLoader.findIcon(PATH + "include.png", PascalIcons.class);

    Icon TYPE = IconLoader.findIcon(PATH + "ntype.png", PascalIcons.class);
    Icon VARIABLE = IconLoader.findIcon(PATH + "nvar.png", PascalIcons.class);
    Icon CONSTANT = IconLoader.findIcon(PATH + "nconst.png", PascalIcons.class);
    Icon PROPERTY = IconLoader.findIcon(PATH + "nproperty.png", PascalIcons.class);
    Icon ROUTINE = IconLoader.findIcon(PATH + "nroutine.png", PascalIcons.class);
    Icon INTERFACE = IconLoader.findIcon(PATH + "ninterface.png", PascalIcons.class);
    Icon CLASS = IconLoader.findIcon(PATH + "nclass.png", PascalIcons.class);
    Icon OBJECT = IconLoader.findIcon(PATH + "nobject.png", PascalIcons.class);
    Icon RECORD = IconLoader.findIcon(PATH + "nrecord.png", PascalIcons.class);
    Icon HELPER = IconLoader.findIcon(PATH + "nhelper.png", PascalIcons.class);

    final class Idea {
        public static final Icon RUN = loadIcon("/general/run.png", "/actions/runAll.svg");
        public static final Icon USED_BY = loadIcon("/general/inheritedMethod.svg", "/general/inheritedMethod.png");

        private static Icon loadIcon(String...paths) {
            for (String path : paths) {
                try {
                    Icon icon = IconLoader.findIcon(path, PascalIcons.class);
                    if ((icon != null) && (icon.getIconWidth() > 1)) {
                        return icon;
                    }
                } catch (Throwable t) {
//                    System.out.println(String.format("Error for icon %s: %s", path, t.getMessage()));
                }
            }
            return null;
        }

    }
}