package librarysystem;
/*
 * INSTRUCCIONES:
 * Copia todo este código en tu archivo LibrarySystem.java.
 * Si NetBeans te puso "package nombrepaquete;", NO borres esa línea.
 */

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

// =============================================================================
// CLASE PRINCIPAL
// =============================================================================
public class LibrarySystem {
    public static void main(String[] args) {
        try {
            // Intentar usar el estilo visual nativo del sistema operativo
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Ignorar si falla
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                new LibraryGUI().setVisible(true);
            }
        });
    }
}