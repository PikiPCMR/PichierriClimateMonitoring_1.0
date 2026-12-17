import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.function.Function;

/** Tema grafico e componenti riutilizzabili: colori, font, bottoni, campi, schede. */
final class Tema {
    private Tema() {}

    // ------------------------------------------------------------ colori
    static final Color BG = new Color(0xF2F5F8);
    static final Color SUPERFICIE = Color.WHITE;
    static final Color TESTO = new Color(0x12212E);
    static final Color TESTO_SOFT = new Color(0x667789);
    static final Color BORDO = new Color(0xE1E7ED);
    static final Color ACCENTO = new Color(0x0E9F8E);
    static final Color ACCENTO_SCURO = new Color(0x087A6D);
    static final Color ACCENTO_CHIARO = new Color(0xE0F5F2);
    static final Color ERRORE = new Color(0xD64545);

    // ------------------------------------------------------------ font
    static final String FAMIGLIA = scegliFont();

    private static String scegliFont() {
        Set<String> disp = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String s : new String[]{"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Roboto", "Noto Sans", "DejaVu Sans"})
            if (disp.contains(s)) return s;
        return Font.SANS_SERIF;
    }

    static Font font(int stile, float dim) {
        return new Font(FAMIGLIA, stile, Math.round(dim)).deriveFont(stile, dim);
    }

    static void qualita(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    static final Cursor MANO = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);

    // ------------------------------------------------------------ etichette di testo
    static JLabel etichetta(String t, int stile, float dim, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(font(stile, dim));
        l.setForeground(c);
        return l;
    }

    /** Testo che va a capo automaticamente. */
    static JTextArea multiriga(String t, float dim, Color c) {
        JTextArea a = new JTextArea(t);
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(false);
        a.setBorder(null);
        a.setFont(font(Font.PLAIN, dim));
        a.setForeground(c);
        a.addComponentListener(new ComponentAdapter() {
            int w = -1;
            @Override public void componentResized(ComponentEvent e) {
                if (a.getWidth() != w) { w = a.getWidth(); a.revalidate(); }
            }
        });
        return a;
    }

    static JComponent chip(String t) {
        JLabel l = new JLabel(t) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                qualita(g);
                g.setColor(ACCENTO_CHIARO);
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g.dispose();
                super.paintComponent(g0);
            }
        };
        l.setOpaque(false);
        l.setFont(font(Font.BOLD, 12));
        l.setForeground(ACCENTO_SCURO);
        l.setBorder(new EmptyBorder(5, 12, 5, 12));
        return l;
    }

    // ------------------------------------------------------------ bottone
    static class Bottone extends JButton {
        enum Tipo { PRIMARIO, SECONDARIO, TESTO, NAV }

        private final Tipo tipo;
        private boolean hover, premuto, attivo;
        private int allineamento = SwingConstants.CENTER;

        Bottone(String testo, Tipo tipo) {
            super(testo);
            this.tipo = tipo;
            setFont(font(Font.BOLD, 13.5f));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(MANO);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; premuto = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { premuto = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { premuto = false; repaint(); }
            });
        }

        void setAttivo(boolean a) { attivo = a; repaint(); }
        void setAllineamento(int a) { allineamento = a; }

        @Override public Dimension getPreferredSize() {
            int w = getFontMetrics(getFont()).stringWidth(getText()) + (tipo == Tipo.PRIMARIO || tipo == Tipo.SECONDARIO ? 44 : 32);
            return new Dimension(w, 40);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            qualita(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D forma = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 12, 12);
            Color fg = TESTO;
            boolean on = isEnabled();
            switch (tipo) {
                case PRIMARIO:
                    g.setColor(!on ? new Color(0xA7D8D2) : premuto ? new Color(0x066A5F) : hover ? ACCENTO_SCURO : ACCENTO);
                    g.fill(forma);
                    fg = Color.WHITE;
                    break;
                case SECONDARIO:
                    g.setColor(hover && on ? BG : SUPERFICIE);
                    g.fill(forma);
                    g.setColor(BORDO);
                    g.draw(forma);
                    fg = on ? TESTO : TESTO_SOFT;
                    break;
                case TESTO:
                    if (hover && on) { g.setColor(ACCENTO_CHIARO); g.fill(forma); }
                    fg = ACCENTO_SCURO;
                    break;
                default: // NAV
                    if (attivo) { g.setColor(ACCENTO_CHIARO); g.fill(forma); }
                    else if (hover) { g.setColor(BG); g.fill(forma); }
                    fg = attivo ? ACCENTO_SCURO : TESTO;
            }
            g.setFont(getFont());
            g.setColor(fg);
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(getText());
            int x = allineamento == SwingConstants.LEFT ? 16 : (w - tw) / 2;
            g.drawString(getText(), x, (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // ------------------------------------------------------------ campi di testo
    private static void sfondoCampo(JComponent c, Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        qualita(g);
        boolean focus = c.hasFocus();
        g.setColor(c.isEnabled() ? Color.WHITE : BG);
        g.fill(new RoundRectangle2D.Float(0, 0, c.getWidth(), c.getHeight(), 12, 12));
        if (focus) {
            g.setColor(new Color(0x0E9F8E, false));
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(1, 1, c.getWidth() - 2, c.getHeight() - 2, 11, 11));
        } else {
            g.setColor(BORDO);
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, 12, 12));
        }
        g.dispose();
    }

    private static void segnaposto(JTextComponent c, Graphics g0, String testo) {
        if (testo == null || !c.isEnabled() || c.getDocument().getLength() > 0) return;
        Graphics2D g = (Graphics2D) g0.create();
        qualita(g);
        g.setFont(c.getFont());
        g.setColor(new Color(0xA3B0BD));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(testo, c.getInsets().left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }

    private static void stileCampo(JTextComponent c) {
        c.setOpaque(false);
        c.setBorder(new EmptyBorder(0, 14, 0, 14));
        c.setFont(font(Font.PLAIN, 14.5f));
        c.setForeground(TESTO);
        c.setCaretColor(ACCENTO);
        c.setSelectionColor(new Color(0xB9E8E1));
        c.setSelectedTextColor(TESTO);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        c.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { c.repaint(); }
            @Override public void focusLost(FocusEvent e) { c.repaint(); }
        });
    }

    static class Campo extends JTextField {
        private final String seg;
        Campo(String segnaposto) { this.seg = segnaposto; stileCampo(this); }
        @Override public Dimension getPreferredSize() { return new Dimension(Math.max(120, super.getPreferredSize().width), 44); }
        @Override protected void paintComponent(Graphics g) { sfondoCampo(this, g); super.paintComponent(g); segnaposto(this, g, seg); }
    }

    static class CampoPassword extends JPasswordField {
        private final String seg;
        CampoPassword(String segnaposto) { this.seg = segnaposto; stileCampo(this); setEchoChar('\u2022'); }
        @Override public Dimension getPreferredSize() { return new Dimension(Math.max(120, super.getPreferredSize().width), 44); }
        @Override protected void paintComponent(Graphics g) { sfondoCampo(this, g); super.paintComponent(g); segnaposto(this, g, seg); }
    }

    // ------------------------------------------------------------ scheda (card)
    static class Scheda extends JPanel {
        private final Color fondo;
        private final int raggio;

        Scheda(LayoutManager lm) { this(lm, SUPERFICIE, 16, 22); }

        Scheda(LayoutManager lm, Color fondo, int raggio, int padding) {
            super(lm);
            this.fondo = fondo;
            this.raggio = raggio;
            setOpaque(false);
            setBorder(new EmptyBorder(padding, padding, padding, padding));
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            qualita(g);
            RoundRectangle2D r = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, raggio, raggio);
            g.setColor(fondo);
            g.fill(r);
            if (fondo == SUPERFICIE) { g.setColor(BORDO); g.draw(r); }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Colonna verticale che si adatta alla larghezza dello scroll pane. */
    static class Colonna extends JPanel implements Scrollable {
        Colonna() { setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); }

        void aggiungi(JComponent c, int spazioSotto) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(c);
            if (spazioSotto > 0) add(Box.createVerticalStrut(spazioSotto));
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    // ------------------------------------------------------------ scroll sottile
    static JScrollPane scroll(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setOpaque(false);
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar b = s.getVerticalScrollBar();
        b.setUI(new BarraUI());
        b.setPreferredSize(new Dimension(10, 0));
        b.setUnitIncrement(18);
        b.setOpaque(false);
        return s;
    }

    private static class BarraUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() { thumbColor = new Color(0xC6D0DA); }
        @Override protected JButton createDecreaseButton(int o) { return vuoto(); }
        @Override protected JButton createIncreaseButton(int o) { return vuoto(); }
        private JButton vuoto() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g = (Graphics2D) g0.create();
            qualita(g);
            g.setColor(thumbColor);
            g.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6));
            g.dispose();
        }
    }

    // ------------------------------------------------------------ punteggio 1-5
    static class Punteggio extends JComponent {
        private int valore;
        private boolean modificabile;
        private int hover = -1;
        private Runnable alCambio;

        Punteggio(boolean modificabile) {
            setOpaque(false);
            setModificabile(modificabile);
            MouseAdapter m = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (!Punteggio.this.modificabile) return;
                    int i = indice(e.getX());
                    if (i >= 0) { setValore(valore == i + 1 ? 0 : i + 1); if (alCambio != null) alCambio.run(); }
                }
                @Override public void mouseMoved(MouseEvent e) { if (Punteggio.this.modificabile) { hover = indice(e.getX()); repaint(); } }
                @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
        }

        private int indice(int x) { int i = x / 40; return (x % 40 < 32 && i < 5) ? i : -1; }

        void setModificabile(boolean m) { modificabile = m; setCursor(m ? MANO : Cursor.getDefaultCursor()); revalidate(); repaint(); }
        void setValore(int v) { valore = v; repaint(); }
        int getValore() { return valore; }
        void setAlCambio(Runnable r) { alCambio = r; }

        @Override public Dimension getPreferredSize() { return modificabile ? new Dimension(5 * 40 - 8, 32) : new Dimension(5 * 30 - 4, 10); }
        @Override public Dimension getMaximumSize() { return getPreferredSize(); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            qualita(g);
            if (modificabile) {
                g.setFont(font(Font.BOLD, 13));
                FontMetrics fm = g.getFontMetrics();
                for (int i = 0; i < 5; i++) {
                    Ellipse2D c = new Ellipse2D.Float(i * 40 + 0.5f, 0.5f, 31, 31);
                    boolean pieno = i < valore;
                    g.setColor(pieno ? ACCENTO : (i == hover ? ACCENTO_CHIARO : Color.WHITE));
                    g.fill(c);
                    g.setColor(pieno ? ACCENTO : (i == hover ? ACCENTO : BORDO));
                    g.draw(c);
                    g.setColor(pieno ? Color.WHITE : TESTO_SOFT);
                    String s = String.valueOf(i + 1);
                    g.drawString(s, i * 40 + (32 - fm.stringWidth(s)) / 2f, (32 - fm.getHeight()) / 2f + fm.getAscent());
                }
            } else {
                for (int i = 0; i < 5; i++) {
                    g.setColor(i < valore ? ACCENTO : BORDO);
                    g.fill(new RoundRectangle2D.Float(i * 30, 1, 26, 8, 8, 8));
                }
            }
            g.dispose();
        }
    }

    // ------------------------------------------------------------ riga di lista
    /** Renderer a due righe (titolo + sottotitolo) per le JList. */
    static <T> ListCellRenderer<T> renderer(Function<T, String[]> f) {
        return (list, v, i, sel, foc) -> {
            String[] s = f.apply(v);
            JPanel p = new JPanel(new BorderLayout(0, 2)) {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    qualita(g);
                    if (sel) { g.setColor(ACCENTO_CHIARO); g.fill(new RoundRectangle2D.Float(0, 2, getWidth(), getHeight() - 4, 12, 12)); }
                    g.dispose();
                }
            };
            p.setOpaque(false);
            p.setBorder(new EmptyBorder(8, 14, 8, 14));
            p.add(etichetta(s[0], Font.BOLD, 14, sel ? ACCENTO_SCURO : TESTO), BorderLayout.NORTH);
            p.add(etichetta(s.length > 1 ? s[1] : " ", Font.PLAIN, 12, TESTO_SOFT), BorderLayout.CENTER);
            return p;
        };
    }
}
