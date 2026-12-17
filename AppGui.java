import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/**
 * Interfaccia grafica moderna per Climate Monitor.
 *
 * Avvio:  javac *.java  &&  java AppGui
 *
 * Usa gli stessi file CSV della versione a console (Main), quindi i dati sono condivisi.
 */
public class AppGui extends JFrame {

    private final CardLayout carte = new CardLayout();
    private final JPanel pagine = new JPanel(carte);
    private final JPanel navDestra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
    private final Toast toast = new Toast();

    Dati.Operatore utente;
    String corrente = "ricerca";

    final PaginaRicerca pRicerca = new PaginaRicerca();
    final PaginaAccesso pAccesso = new PaginaAccesso();
    final PaginaRegistrazione pReg = new PaginaRegistrazione();
    final PaginaOperatore pOp = new PaginaOperatore();

    public AppGui() {
        super("Climate Monitor");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Tema.BG);
        setLayout(new BorderLayout());
        add(costruisciHeader(), BorderLayout.NORTH);

        pagine.setOpaque(false);
        pagine.add(pRicerca, "ricerca");
        pagine.add(pAccesso, "accesso");
        pagine.add(pReg, "registrazione");
        pagine.add(pOp, "operatore");
        add(pagine, BorderLayout.CENTER);

        setGlassPane(toast);
        toast.setVisible(true);
        setSize(1240, 800);
        setMinimumSize(new Dimension(1020, 700));
        setLocationRelativeTo(null);
        aggiornaNav();
        caricaDati();
    }

    // ================================================================ struttura generale

    private JComponent costruisciHeader() {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Tema.BORDO);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        h.setBackground(Color.WHITE);
        h.setBorder(new EmptyBorder(0, 28, 0, 20));
        h.setPreferredSize(new Dimension(10, 65));

        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 16));
        logo.setOpaque(false);
        logo.add(new JComponent() {
            { setPreferredSize(new Dimension(32, 32)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Tema.qualita(g);
                g.setPaint(new GradientPaint(0, 0, new Color(0x19C2AE), 32, 32, new Color(0x087A6D)));
                g.fill(new RoundRectangle2D.Float(0, 0, 32, 32, 10, 10));
                g.setColor(new Color(0xFFD66B));
                g.fill(new Ellipse2D.Float(15, 5, 12, 12));
                g.setColor(Color.WHITE);
                g.fill(new RoundRectangle2D.Float(5, 17, 20, 8, 8, 8));
                g.fill(new Ellipse2D.Float(9, 12, 11, 11));
                g.dispose();
            }
        });
        JLabel nome = Tema.etichetta("Climate Monitor", Font.BOLD, 18, Tema.TESTO);
        logo.add(nome);
        h.add(logo, BorderLayout.WEST);

        navDestra.setOpaque(false);
        h.add(navDestra, BorderLayout.EAST);
        return h;
    }

    void aggiornaNav() {
        navDestra.removeAll();
        navDestra.add(navBtn("Ricerca", "ricerca"));
        if (utente == null) {
            navDestra.add(navBtn("Accedi", "accesso"));
            Tema.Bottone r = new Tema.Bottone("Registrati", Tema.Bottone.Tipo.PRIMARIO);
            r.addActionListener(e -> vai("registrazione"));
            navDestra.add(r);
        } else {
            navDestra.add(navBtn("Area operatore", "operatore"));
            navDestra.add(Tema.chip("@" + utente.userId));
            Tema.Bottone esci = new Tema.Bottone("Esci", Tema.Bottone.Tipo.TESTO);
            esci.addActionListener(e -> logout());
            navDestra.add(esci);
        }
        navDestra.revalidate();
        navDestra.repaint();
    }

    private Tema.Bottone navBtn(String testo, String pagina) {
        Tema.Bottone b = new Tema.Bottone(testo, Tema.Bottone.Tipo.NAV);
        b.setAttivo(corrente.equals(pagina));
        b.addActionListener(e -> vai(pagina));
        return b;
    }

    void vai(String pagina) {
        corrente = pagina;
        if (pagina.equals("operatore")) pOp.aggiorna();
        carte.show(pagine, pagina);
        aggiornaNav();
    }

    void logout() {
        utente = null;
        toast("Disconnesso. A presto!", true);
        vai("ricerca");
    }

    void toast(String msg, boolean ok) { toast.mostra(msg, ok); }

    private void caricaDati() {
        pRicerca.stato("Caricamento dell'archivio dei luoghi…");
        new SwingWorker<Integer, Void>() {
            @Override protected Integer doInBackground() throws Exception { return Dati.carica(); }
            @Override protected void done() {
                try {
                    int n = get();
                    pRicerca.datiPronti(n);
                } catch (Exception e) {
                    pRicerca.stato("Archivio non trovato: metti geonames-and-coordinates.csv nella cartella del programma.");
                    toast("File geonames-and-coordinates.csv non trovato", false);
                }
            }
        }.execute();
    }

    // ================================================================ utilità UI

    static JComponent conEtichetta(String etichetta, JComponent campo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel l = Tema.etichetta(etichetta, Font.BOLD, 12.5f, Tema.TESTO_SOFT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(6));
        p.add(campo);
        return p;
    }

    static JLabel messaggioErrore() {
        JLabel l = Tema.etichetta(" ", Font.PLAIN, 13, Tema.ERRORE);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Centra una scheda larga `larghezza` pixel nella pagina. */
    static JPanel centrata(JComponent contenuto, int larghezza) {
        Tema.Scheda s = new Tema.Scheda(new BorderLayout()) {
            @Override public Dimension getPreferredSize() { return new Dimension(larghezza, super.getPreferredSize().height); }
        };
        s.setBorder(new EmptyBorder(32, 36, 32, 36));
        s.add(contenuto);
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.add(s);
        return p;
    }

    static JList<Dati.Luogo> listaLuoghi(DefaultListModel<Dati.Luogo> m) {
        JList<Dati.Luogo> l = new JList<>(m);
        l.setOpaque(false);
        l.setFixedCellHeight(58);
        l.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        l.setCellRenderer(Tema.renderer(x -> new String[]{x.nome, x.paese}));
        return l;
    }

    static String nomeArea(String id) {
        Dati.Luogo l = Dati.luogo(id);
        return l == null ? "Geoname " + id : l.nome + (l.codice.isEmpty() ? "" : ", " + l.codice);
    }

    // ================================================================ toast

    static class Toast extends JComponent {
        private String msg;
        private boolean ok = true;
        private javax.swing.Timer timer;

        @Override public boolean contains(int x, int y) { return false; }

        void mostra(String m, boolean ok) {
            this.msg = m; this.ok = ok;
            if (timer != null) timer.stop();
            timer = new javax.swing.Timer(3200, e -> { msg = null; repaint(); });
            timer.setRepeats(false);
            timer.start();
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            if (msg == null) return;
            Graphics2D g = (Graphics2D) g0.create();
            Tema.qualita(g);
            g.setFont(Tema.font(Font.BOLD, 14));
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(msg) + 64, h = 48;
            int x = (getWidth() - w) / 2, y = getHeight() - h - 36;
            g.setColor(new Color(0, 0, 0, 30));
            g.fill(new RoundRectangle2D.Float(x, y + 4, w, h, 24, 24));
            g.setColor(new Color(0x12212E));
            g.fill(new RoundRectangle2D.Float(x, y, w, h, 24, 24));
            g.setColor(ok ? new Color(0x2DD4B8) : new Color(0xFF7A70));
            g.fill(new Ellipse2D.Float(x + 20, y + h / 2f - 5, 10, 10));
            g.setColor(Color.WHITE);
            g.drawString(msg, x + 42, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }

    // ================================================================ pagina ricerca

    class PaginaRicerca extends JPanel {
        final DefaultListModel<Dati.Risultato> modello = new DefaultListModel<>();
        final JList<Dati.Risultato> lista = new JList<>(modello);
        final Tema.Campo fNome = new Tema.Campo("Nome del luogo, es. Torino");
        final Tema.Campo fStato = new Tema.Campo("Stato (facoltativo)");
        final Tema.Campo fCoord = new Tema.Campo("Latitudine, longitudine — es. 42.35287, -72.04535");
        final CardLayout cardCampi = new CardLayout();
        final JPanel campi = new JPanel(cardCampi);
        final Tema.Bottone bNome = new Tema.Bottone("Per nome", Tema.Bottone.Tipo.NAV);
        final Tema.Bottone bCoord = new Tema.Bottone("Per coordinate", Tema.Bottone.Tipo.NAV);
        final Tema.Bottone bCerca = new Tema.Bottone("Cerca", Tema.Bottone.Tipo.PRIMARIO);
        final JLabel conteggio = Tema.etichetta(" ", Font.PLAIN, 13, Tema.TESTO_SOFT);
        final Tema.Colonna dettaglio = new Tema.Colonna();
        boolean perNome = true;

        PaginaRicerca() {
            setOpaque(false);
            setLayout(new BorderLayout(0, 20));
            setBorder(new EmptyBorder(26, 32, 28, 32));

            // --- intestazione + barra di ricerca
            JPanel alto = new JPanel();
            alto.setOpaque(false);
            alto.setLayout(new BoxLayout(alto, BoxLayout.Y_AXIS));
            JLabel t = Tema.etichetta("Esplora il clima in tutto il mondo", Font.BOLD, 28, Tema.TESTO);
            JLabel s = Tema.etichetta("Cerca tra oltre 140.000 luoghi e consulta i parametri climatici registrati dagli operatori.", Font.PLAIN, 14.5f, Tema.TESTO_SOFT);
            t.setAlignmentX(LEFT_ALIGNMENT); s.setAlignmentX(LEFT_ALIGNMENT);
            alto.add(t); alto.add(Box.createVerticalStrut(4)); alto.add(s); alto.add(Box.createVerticalStrut(16));

            Tema.Scheda barra = new Tema.Scheda(new BorderLayout(16, 0), Tema.SUPERFICIE, 16, 14);
            JPanel seg = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            seg.setOpaque(false);
            seg.add(bNome); seg.add(bCoord);
            bNome.setAttivo(true);
            JPanel pNome = new JPanel(new GridLayout(1, 2, 12, 0));
            pNome.setOpaque(false);
            pNome.add(fNome); pNome.add(fStato);
            JPanel pCoord = new JPanel(new BorderLayout());
            pCoord.setOpaque(false);
            pCoord.add(fCoord);
            campi.setOpaque(false);
            campi.add(pNome, "nome");
            campi.add(pCoord, "coord");
            barra.add(seg, BorderLayout.WEST);
            barra.add(campi, BorderLayout.CENTER);
            barra.add(bCerca, BorderLayout.EAST);
            barra.setAlignmentX(LEFT_ALIGNMENT);
            alto.add(barra);
            add(alto, BorderLayout.NORTH);

            bNome.addActionListener(e -> modalita(true));
            bCoord.addActionListener(e -> modalita(false));
            bCerca.addActionListener(e -> cerca());
            fNome.addActionListener(e -> cerca());
            fStato.addActionListener(e -> cerca());
            fCoord.addActionListener(e -> cerca());

            // --- risultati + dettaglio
            Tema.Scheda risultati = new Tema.Scheda(new BorderLayout(0, 10), Tema.SUPERFICIE, 16, 16) {
                @Override public Dimension getPreferredSize() { return new Dimension(390, super.getPreferredSize().height); }
            };
            JPanel testa = new JPanel(new BorderLayout());
            testa.setOpaque(false);
            testa.setBorder(new EmptyBorder(2, 6, 0, 6));
            testa.add(Tema.etichetta("Risultati", Font.BOLD, 16, Tema.TESTO), BorderLayout.WEST);
            testa.add(conteggio, BorderLayout.EAST);
            lista.setOpaque(false);
            lista.setFixedCellHeight(62);
            lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            lista.setCellRenderer(Tema.renderer(r -> new String[]{
                    r.luogo.nome,
                    r.luogo.paese + (Double.isNaN(r.km) ? "" : String.format(" · a %.1f km", r.km))}));
            lista.addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    Dati.Risultato r = lista.getSelectedValue();
                    mostraDettaglio(r == null ? null : r.luogo);
                }
            });
            risultati.add(testa, BorderLayout.NORTH);
            risultati.add(Tema.scroll(lista), BorderLayout.CENTER);

            Tema.Scheda dett = new Tema.Scheda(new BorderLayout(), Tema.SUPERFICIE, 16, 28);
            dett.add(Tema.scroll(dettaglio));

            JPanel centro = new JPanel(new BorderLayout(20, 0));
            centro.setOpaque(false);
            centro.add(risultati, BorderLayout.WEST);
            centro.add(dett, BorderLayout.CENTER);
            add(centro, BorderLayout.CENTER);

            mostraDettaglio(null);
        }

        void modalita(boolean nome) {
            perNome = nome;
            bNome.setAttivo(nome);
            bCoord.setAttivo(!nome);
            cardCampi.show(campi, nome ? "nome" : "coord");
            (nome ? fNome : fCoord).requestFocusInWindow();
        }

        void stato(String s) { conteggio.setText(s); }

        void datiPronti(int n) {
            stato(String.format("%,d luoghi in archivio", n));
            toast(String.format("Archivio caricato: %,d luoghi", n), true);
        }

        void cerca() {
            if (!Dati.pronto()) { toast("L'archivio dei luoghi non è ancora pronto", false); return; }
            List<Dati.Risultato> ris;
            if (perNome) {
                String n = fNome.getText().trim();
                if (n.length() < 2) { toast("Scrivi almeno 2 lettere del nome del luogo", false); return; }
                ris = Dati.cercaNome(n, fStato.getText());
            } else {
                double[] c = Dati.leggiCoordinate(fCoord.getText());
                if (c == null) { toast("Coordinate non valide. Esempio: 42.35287, -72.04535", false); return; }
                ris = Dati.cercaCoordinate(c[0], c[1], 20);
            }
            modello.clear();
            for (Dati.Risultato r : ris) modello.addElement(r);
            if (ris.isEmpty()) {
                stato("Nessun risultato");
                mostraDettaglio(null);
            } else {
                stato(ris.size() + (ris.size() >= 300 ? "+ risultati" : ris.size() == 1 ? " risultato" : " risultati"));
                lista.setSelectedIndex(0);
            }
        }

        void mostraDettaglio(Dati.Luogo l) {
            dettaglio.removeAll();
            if (l == null) {
                dettaglio.add(Box.createVerticalStrut(90));
                JLabel a = Tema.etichetta("Nessun luogo selezionato", Font.BOLD, 18, Tema.TESTO);
                JLabel b = Tema.etichetta("Cerca un luogo e selezionalo per vedere i dettagli.", Font.PLAIN, 14, Tema.TESTO_SOFT);
                a.setAlignmentX(CENTER_ALIGNMENT); b.setAlignmentX(CENTER_ALIGNMENT);
                dettaglio.add(a); dettaglio.add(Box.createVerticalStrut(6)); dettaglio.add(b);
            } else {
                dettaglio.aggiungi(Tema.etichetta(l.nome, Font.BOLD, 28, Tema.TESTO), 2);
                dettaglio.aggiungi(Tema.etichetta(l.paese + " (" + l.codice + ")", Font.PLAIN, 15, Tema.TESTO_SOFT), 14);
                JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                chips.setOpaque(false);
                JComponent c1 = Tema.chip("\uD83D\uDCCD " + l.coordinate), c2 = Tema.chip("Geoname " + l.id);
                chips.add(c1); chips.add(Box.createHorizontalStrut(8)); chips.add(c2);
                chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
                dettaglio.aggiungi(chips, 26);
                dettaglio.aggiungi(Tema.etichetta("Parametri climatici", Font.BOLD, 19, Tema.TESTO), 12);

                List<Dati.Rilevazione> rilev = Dati.rilevazioni(l.id);
                if (rilev.isEmpty()) {
                    Tema.Scheda v = new Tema.Scheda(new BorderLayout(0, 4), Tema.BG, 14, 20);
                    v.add(Tema.etichetta("Nessun dato disponibile", Font.BOLD, 15, Tema.TESTO), BorderLayout.NORTH);
                    v.add(Tema.multiriga("Nessun operatore ha ancora registrato parametri climatici per quest'area.", 13.5f, Tema.TESTO_SOFT), BorderLayout.CENTER);
                    dettaglio.aggiungi(v, 0);
                }
                for (Dati.Rilevazione r : rilev) {
                    dettaglio.aggiungi(Tema.etichetta("Rilevazione di @" + r.operatore, Font.PLAIN, 13.5f, Tema.TESTO_SOFT), 10);
                    JPanel griglia = new JPanel(new GridLayout(0, 2, 12, 12));
                    griglia.setOpaque(false);
                    for (int i = 0; i < Dati.PARAMETRI.length; i++) griglia.add(tessera(Dati.ETICHETTE[i], Dati.leggiValore(r.valori[i])));
                    dettaglio.aggiungi(griglia, 18);
                }
            }
            dettaglio.revalidate();
            dettaglio.repaint();
            SwingUtilities.invokeLater(() -> dettaglio.scrollRectToVisible(new Rectangle(0, 0, 1, 1)));
        }

        JComponent tessera(String nome, Dati.Valore v) {
            Tema.Scheda t = new Tema.Scheda(new BorderLayout(0, 8), Tema.BG, 14, 14);
            JPanel su = new JPanel(new BorderLayout());
            su.setOpaque(false);
            su.add(Tema.etichetta(nome, Font.BOLD, 13.5f, Tema.TESTO), BorderLayout.WEST);
            su.add(Tema.etichetta(v.punteggio == 0 ? "n/d" : v.punteggio + " / 5", Font.BOLD, 13.5f,
                    v.punteggio == 0 ? Tema.TESTO_SOFT : Tema.ACCENTO_SCURO), BorderLayout.EAST);
            Tema.Punteggio p = new Tema.Punteggio(false);
            p.setValore(v.punteggio);
            JPanel mezzo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            mezzo.setOpaque(false);
            mezzo.add(p);
            t.add(su, BorderLayout.NORTH);
            t.add(mezzo, BorderLayout.CENTER);
            t.add(Tema.multiriga(v.nota.isEmpty() ? (v.punteggio == 0 ? "Non specificato" : "Nessuna nota") : v.nota, 12.5f, Tema.TESTO_SOFT), BorderLayout.SOUTH);
            return t;
        }
    }

    // ================================================================ accesso

    class PaginaAccesso extends JPanel {
        final Tema.Campo fUser = new Tema.Campo("Il tuo UserID");
        final Tema.CampoPassword fPass = new Tema.CampoPassword("La tua password");
        final JLabel errore = messaggioErrore();

        PaginaAccesso() {
            setOpaque(false);
            setLayout(new BorderLayout());
            JPanel f = new JPanel();
            f.setLayout(new BoxLayout(f, BoxLayout.Y_AXIS));
            f.setOpaque(false);
            JLabel t = Tema.etichetta("Bentornato", Font.BOLD, 28, Tema.TESTO);
            JLabel s = Tema.etichetta("Accedi per gestire centri e parametri climatici.", Font.PLAIN, 14, Tema.TESTO_SOFT);
            t.setAlignmentX(LEFT_ALIGNMENT); s.setAlignmentX(LEFT_ALIGNMENT);
            f.add(t); f.add(Box.createVerticalStrut(4)); f.add(s); f.add(Box.createVerticalStrut(26));
            f.add(conEtichetta("UserID", fUser)); f.add(Box.createVerticalStrut(16));
            f.add(conEtichetta("Password", fPass)); f.add(Box.createVerticalStrut(10));
            f.add(errore); f.add(Box.createVerticalStrut(10));
            Tema.Bottone ok = new Tema.Bottone("Accedi", Tema.Bottone.Tipo.PRIMARIO);
            ok.setAlignmentX(LEFT_ALIGNMENT);
            ok.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            ok.setPreferredSize(new Dimension(100, 44));
            f.add(ok); f.add(Box.createVerticalStrut(14));
            Tema.Bottone reg = new Tema.Bottone("Non hai un account? Registrati", Tema.Bottone.Tipo.TESTO);
            reg.setAlignmentX(LEFT_ALIGNMENT);
            f.add(reg);
            add(centrata(f, 460));

            ok.addActionListener(e -> accedi());
            fUser.addActionListener(e -> fPass.requestFocusInWindow());
            fPass.addActionListener(e -> accedi());
            reg.addActionListener(e -> vai("registrazione"));
        }

        void accedi() {
            String u = fUser.getText().trim(), p = new String(fPass.getPassword());
            if (u.isEmpty() || p.isEmpty()) { errore.setText("Inserisci UserID e password."); return; }
            Dati.Operatore o = Dati.login(u, p);
            if (o == null) { errore.setText("Credenziali non valide."); return; }
            utente = o;
            errore.setText(" ");
            fPass.setText("");
            toast("Bentornato, " + o.nomeCognome + "!", true);
            vai("operatore");
        }
    }

    // ================================================================ registrazione

    class PaginaRegistrazione extends JPanel {
        final Tema.Campo fNome = new Tema.Campo("Mario Rossi");
        final Tema.Campo fCf = new Tema.Campo("16 caratteri");
        final Tema.Campo fMail = new Tema.Campo("nome@esempio.it");
        final Tema.Campo fUser = new Tema.Campo("Scegli un UserID");
        final Tema.CampoPassword fPass = new Tema.CampoPassword("Almeno 6 caratteri");
        final JLabel errore = messaggioErrore();

        PaginaRegistrazione() {
            setOpaque(false);
            setLayout(new BorderLayout());
            JPanel f = new JPanel();
            f.setLayout(new BoxLayout(f, BoxLayout.Y_AXIS));
            f.setOpaque(false);
            JLabel t = Tema.etichetta("Crea il tuo profilo", Font.BOLD, 28, Tema.TESTO);
            JLabel s = Tema.etichetta("Come operatore potrai registrare centri e inserire parametri climatici.", Font.PLAIN, 14, Tema.TESTO_SOFT);
            t.setAlignmentX(LEFT_ALIGNMENT); s.setAlignmentX(LEFT_ALIGNMENT);
            f.add(t); f.add(Box.createVerticalStrut(4)); f.add(s); f.add(Box.createVerticalStrut(22));

            JPanel riga1 = new JPanel(new GridLayout(1, 2, 14, 0));
            riga1.setOpaque(false);
            riga1.add(conEtichetta("Nome e cognome", fNome));
            riga1.add(conEtichetta("Codice fiscale", fCf));
            riga1.setAlignmentX(LEFT_ALIGNMENT);
            f.add(riga1); f.add(Box.createVerticalStrut(14));
            f.add(conEtichetta("Email", fMail)); f.add(Box.createVerticalStrut(14));
            JPanel riga2 = new JPanel(new GridLayout(1, 2, 14, 0));
            riga2.setOpaque(false);
            riga2.add(conEtichetta("UserID", fUser));
            riga2.add(conEtichetta("Password", fPass));
            riga2.setAlignmentX(LEFT_ALIGNMENT);
            f.add(riga2); f.add(Box.createVerticalStrut(10));
            f.add(errore); f.add(Box.createVerticalStrut(10));
            Tema.Bottone ok = new Tema.Bottone("Crea account", Tema.Bottone.Tipo.PRIMARIO);
            ok.setAlignmentX(LEFT_ALIGNMENT);
            ok.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            ok.setPreferredSize(new Dimension(100, 44));
            f.add(ok); f.add(Box.createVerticalStrut(14));
            Tema.Bottone acc = new Tema.Bottone("Hai già un account? Accedi", Tema.Bottone.Tipo.TESTO);
            acc.setAlignmentX(LEFT_ALIGNMENT);
            f.add(acc);
            add(centrata(f, 620));

            ok.addActionListener(e -> registra());
            fPass.addActionListener(e -> registra());
            acc.addActionListener(e -> vai("accesso"));
        }

        void registra() {
            String n = fNome.getText().trim(), cf = fCf.getText().trim().toUpperCase(), m = fMail.getText().trim(),
                    u = fUser.getText().trim(), p = new String(fPass.getPassword());
            if (n.isEmpty() || cf.isEmpty() || m.isEmpty() || u.isEmpty() || p.isEmpty()) { errore.setText("Compila tutti i campi."); return; }
            if (Dati.contieneSep(n, cf, m, u, p)) { errore.setText("Il carattere ; non è consentito."); return; }
            if (!cf.matches("[A-Z0-9]{16}")) { errore.setText("Il codice fiscale deve avere 16 caratteri alfanumerici."); return; }
            if (!m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) { errore.setText("Indirizzo email non valido."); return; }
            if (p.length() < 6) { errore.setText("La password deve avere almeno 6 caratteri."); return; }
            String err = Dati.registra(n, cf, m, u, p);
            if (err != null) { errore.setText(err); return; }
            errore.setText(" ");
            for (Tema.Campo c : new Tema.Campo[]{fNome, fCf, fMail, fUser}) c.setText("");
            fPass.setText("");
            pAccesso.fUser.setText(u);
            toast("Registrazione completata. Ora puoi accedere.", true);
            vai("accesso");
            pAccesso.fPass.requestFocusInWindow();
        }
    }

    // ================================================================ area operatore

    class PaginaOperatore extends JPanel {
        final CardLayout cartePag = new CardLayout();
        final JPanel contenuto = new JPanel(cartePag);
        final JLabel saluto = Tema.etichetta(" ", Font.BOLD, 16, Tema.TESTO);
        final JLabel sottoSaluto = Tema.etichetta(" ", Font.PLAIN, 13, Tema.TESTO_SOFT);
        final JComponent avatar = new JComponent() {
            { setPreferredSize(new Dimension(52, 52)); setMaximumSize(new Dimension(52, 52)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Tema.qualita(g);
                g.setColor(Tema.ACCENTO_CHIARO);
                g.fill(new Ellipse2D.Float(0, 0, 52, 52));
                g.setColor(Tema.ACCENTO_SCURO);
                g.setFont(Tema.font(Font.BOLD, 22));
                String i = utente == null ? "?" : utente.nomeCognome.substring(0, 1).toUpperCase();
                FontMetrics fm = g.getFontMetrics();
                g.drawString(i, (52 - fm.stringWidth(i)) / 2, (52 - fm.getHeight()) / 2 + fm.getAscent());
                g.dispose();
            }
        };
        final Tema.Bottone nCentri = new Tema.Bottone("I miei centri", Tema.Bottone.Tipo.NAV);
        final Tema.Bottone nNuovo = new Tema.Bottone("Registra centro", Tema.Bottone.Tipo.NAV);
        final Tema.Bottone nParam = new Tema.Bottone("Parametri climatici", Tema.Bottone.Tipo.NAV);

        final SottoCentri sCentri = new SottoCentri();
        final SottoNuovoCentro sNuovo = new SottoNuovoCentro();
        final SottoParametri sParam = new SottoParametri();

        PaginaOperatore() {
            setOpaque(false);
            setLayout(new BorderLayout(20, 0));
            setBorder(new EmptyBorder(26, 32, 28, 32));

            Tema.Scheda lato = new Tema.Scheda(new BorderLayout(), Tema.SUPERFICIE, 16, 18) {
                @Override public Dimension getPreferredSize() { return new Dimension(260, super.getPreferredSize().height); }
            };
            JPanel col = new JPanel();
            col.setOpaque(false);
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            avatar.setAlignmentX(LEFT_ALIGNMENT); saluto.setAlignmentX(LEFT_ALIGNMENT); sottoSaluto.setAlignmentX(LEFT_ALIGNMENT);
            col.add(avatar); col.add(Box.createVerticalStrut(12)); col.add(saluto); col.add(Box.createVerticalStrut(2)); col.add(sottoSaluto);
            col.add(Box.createVerticalStrut(22));
            for (Tema.Bottone b : new Tema.Bottone[]{nCentri, nNuovo, nParam}) {
                b.setAllineamento(SwingConstants.LEFT);
                b.setAlignmentX(LEFT_ALIGNMENT);
                b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
                col.add(b); col.add(Box.createVerticalStrut(4));
            }
            lato.add(col, BorderLayout.NORTH);
            add(lato, BorderLayout.WEST);

            contenuto.setOpaque(false);
            contenuto.add(sCentri, "centri");
            contenuto.add(sNuovo, "nuovo");
            contenuto.add(sParam, "parametri");
            add(contenuto, BorderLayout.CENTER);

            nCentri.addActionListener(e -> mostra("centri"));
            nNuovo.addActionListener(e -> mostra("nuovo"));
            nParam.addActionListener(e -> mostra("parametri"));
        }

        void aggiorna() {
            if (utente == null) return;
            saluto.setText(utente.nomeCognome);
            sottoSaluto.setText("@" + utente.userId);
            avatar.repaint();
            mostra("centri");
        }

        void mostra(String pag) {
            nCentri.setAttivo(pag.equals("centri"));
            nNuovo.setAttivo(pag.equals("nuovo"));
            nParam.setAttivo(pag.equals("parametri"));
            if (pag.equals("centri")) sCentri.ricarica();
            if (pag.equals("parametri")) sParam.ricarica();
            cartePag.show(contenuto, pag);
        }

        JPanel titolo(String t, String sub, JComponent azione) {
            JPanel p = new JPanel(new BorderLayout());
            p.setOpaque(false);
            JPanel a = new JPanel();
            a.setOpaque(false);
            a.setLayout(new BoxLayout(a, BoxLayout.Y_AXIS));
            JLabel l1 = Tema.etichetta(t, Font.BOLD, 26, Tema.TESTO), l2 = Tema.etichetta(sub, Font.PLAIN, 14, Tema.TESTO_SOFT);
            l1.setAlignmentX(LEFT_ALIGNMENT); l2.setAlignmentX(LEFT_ALIGNMENT);
            a.add(l1); a.add(Box.createVerticalStrut(3)); a.add(l2);
            p.add(a, BorderLayout.WEST);
            if (azione != null) {
                JPanel e = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 6));
                e.setOpaque(false);
                e.add(azione);
                p.add(e, BorderLayout.EAST);
            }
            p.setBorder(new EmptyBorder(0, 0, 18, 0));
            return p;
        }

        // ---------------------------------------------------- I miei centri
        class SottoCentri extends JPanel {
            final Tema.Colonna lista = new Tema.Colonna();

            SottoCentri() {
                setOpaque(false);
                setLayout(new BorderLayout());
                Tema.Bottone nuovo = new Tema.Bottone("+  Nuovo centro", Tema.Bottone.Tipo.PRIMARIO);
                nuovo.addActionListener(e -> mostra("nuovo"));
                add(titolo("I miei centri", "I centri di monitoraggio che hai registrato.", nuovo), BorderLayout.NORTH);
                add(Tema.scroll(lista), BorderLayout.CENTER);
            }

            void ricarica() {
                lista.removeAll();
                List<Dati.Centro> cs = Dati.centri(utente.userId);
                if (cs.isEmpty()) {
                    Tema.Scheda v = new Tema.Scheda(new BorderLayout(0, 6), Tema.SUPERFICIE, 16, 28);
                    v.add(Tema.etichetta("Nessun centro registrato", Font.BOLD, 18, Tema.TESTO), BorderLayout.NORTH);
                    v.add(Tema.multiriga("Registra il tuo primo centro di monitoraggio per iniziare a inserire parametri climatici.", 14, Tema.TESTO_SOFT), BorderLayout.CENTER);
                    lista.aggiungi(v, 0);
                }
                for (Dati.Centro c : cs) lista.aggiungi(scheda(c), 12);
                lista.revalidate();
                lista.repaint();
            }

            JComponent scheda(Dati.Centro c) {
                Tema.Scheda s = new Tema.Scheda(new BorderLayout(0, 12), Tema.SUPERFICIE, 16, 22);
                JPanel su = new JPanel();
                su.setOpaque(false);
                su.setLayout(new BoxLayout(su, BoxLayout.Y_AXIS));
                JLabel n = Tema.etichetta(c.nome, Font.BOLD, 18, Tema.TESTO), i = Tema.etichetta(c.indirizzo, Font.PLAIN, 14, Tema.TESTO_SOFT);
                n.setAlignmentX(LEFT_ALIGNMENT); i.setAlignmentX(LEFT_ALIGNMENT);
                su.add(n); su.add(Box.createVerticalStrut(2)); su.add(i);
                s.add(su, BorderLayout.NORTH);

                List<String> nomi = new ArrayList<>();
                for (String id : c.aree) nomi.add(nomeArea(id));
                JPanel giu = new JPanel(new BorderLayout(0, 6));
                giu.setOpaque(false);
                giu.add(Tema.etichetta("AREE DI INTERESSE · " + c.aree.size(), Font.BOLD, 11.5f, Tema.TESTO_SOFT), BorderLayout.NORTH);
                giu.add(Tema.multiriga(String.join("  ·  ", nomi), 14, Tema.TESTO), BorderLayout.CENTER);
                s.add(giu, BorderLayout.CENTER);
                return s;
            }
        }

        // ---------------------------------------------------- Registra centro
        class SottoNuovoCentro extends JPanel {
            final Tema.Campo fNome = new Tema.Campo("es. Centro Alpi Occidentali");
            final Tema.Campo fIndirizzo = new Tema.Campo("Via, CAP, località");
            final Tema.Campo fCerca = new Tema.Campo("Cerca un'area di interesse per nome…");
            final DefaultListModel<Dati.Luogo> trovati = new DefaultListModel<>();
            final DefaultListModel<Dati.Luogo> scelti = new DefaultListModel<>();
            final JList<Dati.Luogo> lTrovati = listaLuoghi(trovati), lScelti = listaLuoghi(scelti);
            final JLabel errore = messaggioErrore();

            SottoNuovoCentro() {
                setOpaque(false);
                setLayout(new BorderLayout());
                add(titolo("Registra un centro", "Indica nome, indirizzo e le aree che il centro monitora.", null), BorderLayout.NORTH);

                Tema.Scheda s = new Tema.Scheda(new BorderLayout(0, 14), Tema.SUPERFICIE, 16, 26);
                JPanel campi = new JPanel(new GridLayout(1, 2, 16, 0));
                campi.setOpaque(false);
                campi.add(conEtichetta("Nome del centro", fNome));
                campi.add(conEtichetta("Indirizzo fisico", fIndirizzo));

                JPanel aree = new JPanel(new BorderLayout(0, 8));
                aree.setOpaque(false);
                aree.add(conEtichetta("Aree di interesse", fCerca), BorderLayout.NORTH);
                JPanel due = new JPanel(new GridLayout(1, 2, 16, 0));
                due.setOpaque(false);
                due.add(colonnaLista("Risultati — doppio clic per aggiungere", lTrovati));
                due.add(colonnaLista("Aree selezionate — doppio clic per rimuovere", lScelti));
                aree.add(due, BorderLayout.CENTER);

                JPanel su = new JPanel(new BorderLayout(0, 16));
                su.setOpaque(false);
                su.add(campi, BorderLayout.NORTH);
                su.add(aree, BorderLayout.CENTER);
                s.add(su, BorderLayout.CENTER);

                JPanel pie = new JPanel(new BorderLayout());
                pie.setOpaque(false);
                pie.add(errore, BorderLayout.WEST);
                JPanel bt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
                bt.setOpaque(false);
                Tema.Bottone annulla = new Tema.Bottone("Annulla", Tema.Bottone.Tipo.SECONDARIO);
                Tema.Bottone salva = new Tema.Bottone("Salva centro", Tema.Bottone.Tipo.PRIMARIO);
                bt.add(annulla); bt.add(salva);
                pie.add(bt, BorderLayout.EAST);
                s.add(pie, BorderLayout.SOUTH);
                add(s, BorderLayout.CENTER);

                fCerca.getDocument().addDocumentListener(new DocumentListener() {
                    public void insertUpdate(DocumentEvent e) { cerca(); }
                    public void removeUpdate(DocumentEvent e) { cerca(); }
                    public void changedUpdate(DocumentEvent e) { cerca(); }
                });
                lTrovati.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) aggiungi(); }
                });
                lScelti.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        if (e.getClickCount() == 2 && lScelti.getSelectedIndex() >= 0) scelti.remove(lScelti.getSelectedIndex());
                    }
                });
                fCerca.addActionListener(e -> { if (!trovati.isEmpty()) { lTrovati.setSelectedIndex(0); aggiungi(); } });
                annulla.addActionListener(e -> { pulisci(); mostra("centri"); });
                salva.addActionListener(e -> salva());
            }

            JComponent colonnaLista(String titolo, JList<Dati.Luogo> l) {
                Tema.Scheda p = new Tema.Scheda(new BorderLayout(0, 6), Tema.BG, 14, 10);
                JLabel t = Tema.etichetta(titolo, Font.BOLD, 12, Tema.TESTO_SOFT);
                t.setBorder(new EmptyBorder(2, 6, 0, 0));
                p.add(t, BorderLayout.NORTH);
                p.add(Tema.scroll(l), BorderLayout.CENTER);
                return p;
            }

            void cerca() {
                trovati.clear();
                String q = fCerca.getText().trim();
                if (q.length() < 2 || !Dati.pronto()) return;
                int n = 0;
                for (Dati.Risultato r : Dati.cercaNome(q, "")) { trovati.addElement(r.luogo); if (++n >= 60) break; }
            }

            void aggiungi() {
                Dati.Luogo l = lTrovati.getSelectedValue();
                if (l == null) return;
                for (int i = 0; i < scelti.size(); i++) if (scelti.get(i).id.equals(l.id)) { toast("Area già aggiunta", false); return; }
                scelti.addElement(l);
            }

            void pulisci() {
                fNome.setText(""); fIndirizzo.setText(""); fCerca.setText("");
                scelti.clear(); trovati.clear(); errore.setText(" ");
            }

            void salva() {
                String n = fNome.getText().trim(), ind = fIndirizzo.getText().trim();
                if (n.isEmpty() || ind.isEmpty()) { errore.setText("Inserisci nome e indirizzo del centro."); return; }
                if (Dati.contieneSep(n, ind)) { errore.setText("Il carattere ; non è consentito."); return; }
                if (scelti.isEmpty()) { errore.setText("Aggiungi almeno un'area di interesse."); return; }
                List<String> ids = new ArrayList<>();
                for (int i = 0; i < scelti.size(); i++) ids.add(scelti.get(i).id);
                if (!Dati.salvaCentro(n, ind, ids, utente.userId)) { errore.setText("Errore durante il salvataggio."); return; }
                pulisci();
                toast("Centro di monitoraggio registrato", true);
                mostra("centri");
            }
        }

        // ---------------------------------------------------- Parametri climatici
        class SottoParametri extends JPanel {
            final DefaultListModel<Dati.Luogo> aree = new DefaultListModel<>();
            final JList<Dati.Luogo> lAree = listaLuoghi(aree);
            final Tema.Punteggio[] punti = new Tema.Punteggio[Dati.PARAMETRI.length];
            final Tema.Campo[] note = new Tema.Campo[Dati.PARAMETRI.length];
            final JLabel titoloArea = Tema.etichetta(" ", Font.BOLD, 20, Tema.TESTO);
            final JLabel stato = Tema.etichetta(" ", Font.PLAIN, 13.5f, Tema.TESTO_SOFT);
            final Tema.Bottone salva = new Tema.Bottone("Salva parametri", Tema.Bottone.Tipo.PRIMARIO);
            final CardLayout cardForm = new CardLayout();
            final JPanel destra = new JPanel(cardForm);

            SottoParametri() {
                setOpaque(false);
                setLayout(new BorderLayout());
                add(titolo("Parametri climatici", "Scegli un'area dei tuoi centri e assegna un punteggio da 1 a 5 a ogni parametro.", null), BorderLayout.NORTH);

                Tema.Scheda sx = new Tema.Scheda(new BorderLayout(0, 8), Tema.SUPERFICIE, 16, 16) {
                    @Override public Dimension getPreferredSize() { return new Dimension(320, super.getPreferredSize().height); }
                };
                JLabel t = Tema.etichetta("Le tue aree", Font.BOLD, 16, Tema.TESTO);
                t.setBorder(new EmptyBorder(2, 6, 0, 0));
                sx.add(t, BorderLayout.NORTH);
                sx.add(Tema.scroll(lAree), BorderLayout.CENTER);

                Tema.Colonna righe = new Tema.Colonna();
                righe.setBorder(new EmptyBorder(0, 0, 0, 14));
                righe.aggiungi(titoloArea, 2);
                righe.aggiungi(stato, 14);
                for (int i = 0; i < Dati.PARAMETRI.length; i++) {
                    punti[i] = new Tema.Punteggio(true);
                    note[i] = new Tema.Campo("Nota facoltativa (max 256 caratteri)");
                    JPanel r = new JPanel(new BorderLayout(0, 8));
                    r.setOpaque(false);
                    JPanel top = new JPanel(new BorderLayout());
                    top.setOpaque(false);
                    top.add(Tema.etichetta(Dati.ETICHETTE[i], Font.BOLD, 14.5f, Tema.TESTO), BorderLayout.WEST);
                    top.add(punti[i], BorderLayout.EAST);
                    r.add(top, BorderLayout.NORTH);
                    r.add(note[i], BorderLayout.CENTER);
                    r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
                    righe.aggiungi(r, 16);
                }
                JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                pie.setOpaque(false);
                pie.add(salva);
                righe.aggiungi(pie, 0);

                Tema.Scheda dx = new Tema.Scheda(new BorderLayout(), Tema.SUPERFICIE, 16, 26);
                dx.add(Tema.scroll(righe));

                Tema.Scheda vuoto = new Tema.Scheda(new BorderLayout(0, 6), Tema.SUPERFICIE, 16, 30);
                vuoto.add(Tema.etichetta("Nessuna area disponibile", Font.BOLD, 18, Tema.TESTO), BorderLayout.NORTH);
                vuoto.add(Tema.multiriga("Registra prima un centro di monitoraggio con almeno un'area di interesse.", 14, Tema.TESTO_SOFT), BorderLayout.CENTER);

                destra.setOpaque(false);
                destra.add(dx, "form");
                destra.add(vuoto, "vuoto");

                JPanel centro = new JPanel(new BorderLayout(20, 0));
                centro.setOpaque(false);
                centro.add(sx, BorderLayout.WEST);
                centro.add(destra, BorderLayout.CENTER);
                add(centro, BorderLayout.CENTER);

                lAree.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) caricaForm(lAree.getSelectedValue()); });
                salva.addActionListener(e -> salva());
            }

            void ricarica() {
                aree.clear();
                Set<String> visti = new LinkedHashSet<>();
                for (Dati.Centro c : Dati.centri(utente.userId)) visti.addAll(c.aree);
                for (String id : visti) {
                    Dati.Luogo l = Dati.luogo(id);
                    aree.addElement(l != null ? l : Dati.Luogo.sconosciuto(id));
                }
                cardForm.show(destra, aree.isEmpty() ? "vuoto" : "form");
                if (!aree.isEmpty()) lAree.setSelectedIndex(0);
            }

            void caricaForm(Dati.Luogo l) {
                if (l == null || utente == null) return;
                titoloArea.setText(l.nome + (l.codice.isEmpty() ? "" : " · " + l.paese));
                Dati.Rilevazione r = Dati.rilevazione(utente.userId, l.id);
                boolean bloccato = r != null;
                stato.setText(bloccato ? "Hai già inserito i parametri per quest'area: sono mostrati in sola lettura."
                                       : "Assegna un punteggio a tutti i parametri.");
                for (int i = 0; i < punti.length; i++) {
                    Dati.Valore v = bloccato ? Dati.leggiValore(r.valori[i]) : new Dati.Valore(0, "");
                    punti[i].setValore(v.punteggio);
                    punti[i].setModificabile(!bloccato);
                    note[i].setText(v.nota);
                    note[i].setEnabled(!bloccato);
                }
                salva.setEnabled(!bloccato);
            }

            void salva() {
                Dati.Luogo l = lAree.getSelectedValue();
                if (l == null) return;
                String[] valori = new String[punti.length];
                for (int i = 0; i < punti.length; i++) {
                    String nota = note[i].getText().trim();
                    if (punti[i].getValore() == 0) { toast("Assegna un punteggio a «" + Dati.ETICHETTE[i] + "»", false); return; }
                    if (Dati.contieneSep(nota)) { toast("Il carattere ; non è consentito nelle note", false); return; }
                    if (nota.length() > 256) { toast("Nota troppo lunga: «" + Dati.ETICHETTE[i] + "» (max 256)", false); return; }
                    valori[i] = Dati.scriviValore(punti[i].getValore(), nota);
                }
                if (Dati.rilevazione(utente.userId, l.id) != null) { toast("Parametri già inseriti per quest'area", false); caricaForm(l); return; }
                if (Dati.salvaRilevazione(utente.userId, l.id, valori)) {
                    toast("Parametri climatici salvati", true);
                    caricaForm(l);
                } else toast("Errore durante il salvataggio", false);
            }
        }
    }

    // ================================================================ avvio

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> new AppGui().setVisible(true));
    }
}
