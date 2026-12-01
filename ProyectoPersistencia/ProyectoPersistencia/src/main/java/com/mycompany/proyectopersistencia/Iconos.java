package com.mycompany.proyectopersistencia;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

final class Iconos {

    private Iconos() {
    }

    static Icon guardar(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = prepara(g);
                g2.setColor(color);
                g2.fillRoundRect(x + 1, y + 1, 14, 14, 2, 2);
                g2.setColor(Color.WHITE);
                g2.fillRect(x + 4, y + 2, 7, 5);
                g2.fillRect(x + 3, y + 9, 10, 5);
                g2.setColor(color);
                g2.fillRect(x + 5, y + 10, 2, 3);
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };
    }

    static Icon eliminar(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = prepara(g);
                g2.setColor(color);
                g2.drawLine(x + 3, y + 4, x + 13, y + 4);
                g2.fillRect(x + 6, y + 1, 4, 2);
                g2.drawRect(x + 4, y + 4, 8, 11);
                g2.drawLine(x + 7, y + 6, x + 7, y + 13);
                g2.drawLine(x + 9, y + 6, x + 9, y + 13);
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };
    }

    static Icon exportar(Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = prepara(g);
                g2.setColor(color);
                g2.drawLine(x + 8, y + 1, x + 8, y + 9);
                g2.drawLine(x + 8, y + 9, x + 5, y + 6);
                g2.drawLine(x + 8, y + 9, x + 11, y + 6);
                g2.drawRect(x + 2, y + 11, 12, 3);
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        };
    }

    private static Graphics2D prepara(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setStroke(new BasicStroke(1.4f));
        return g2;
    }
}
