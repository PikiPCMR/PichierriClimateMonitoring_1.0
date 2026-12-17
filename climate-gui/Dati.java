import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.*;

/**
 * Livello dati dell'interfaccia grafica.
 *
 * Legge e scrive gli STESSI file CSV (separatore ";") usati dalla versione a console,
 * quindi le due interfacce sono completamente intercambiabili.
 */
final class Dati {
    private Dati() {}

    static final String SEP = ";";
    static final Path F_GEO = Paths.get("geonames-and-coordinates.csv");
    static final Path F_OPERATORI = Paths.get("operatori-registrati.csv");
    static final Path F_CENTRI = Paths.get("centri-monitoraggio.csv");
    static final Path F_PARAMETRI = Paths.get("parametri-climatici.csv");

    /** Chiavi dei parametri nel file (stesso ordine della versione a console). */
    static final String[] PARAMETRI = {"vento", "umidita", "pressione", "temperatura",
            "precipitazioni", "altitudine-giacciai", "massa-ghiacciai"};
    static final String[] ETICHETTE = {"Vento", "Umidità", "Pressione", "Temperatura",
            "Precipitazioni", "Altitudine ghiacciai", "Massa ghiacciai"};

    // ---------------------------------------------------------------- modelli

    static class Luogo {
        final String id, nome, codice, paese, coordinate, chiave;
        final double lat, lon;

        Luogo(String id, String nome, String ascii, String codice, String paese, String coordinate, double lat, double lon) {
            this.id = id; this.nome = nome; this.codice = codice; this.paese = paese;
            this.coordinate = coordinate; this.lat = lat; this.lon = lon;
            this.chiave = norm(nome) + "|" + ascii.toLowerCase();
        }

        static Luogo sconosciuto(String id) {
            return new Luogo(id, "Geoname " + id, "", "", "Area non presente nell'archivio", "", Double.NaN, Double.NaN);
        }
    }

    static class Risultato {
        final Luogo luogo; final double km;
        Risultato(Luogo l, double km) { this.luogo = l; this.km = km; }
    }

    static class Operatore {
        final String nomeCognome, codiceFiscale, email, userId, password;
        Operatore(String n, String c, String e, String u, String p) {
            nomeCognome = n; codiceFiscale = c; email = e; userId = u; password = p;
        }
    }

    static class Centro {
        final String nome, indirizzo, operatore; final List<String> aree;
        Centro(String n, String i, List<String> a, String o) { nome = n; indirizzo = i; aree = a; operatore = o; }
    }

    static class Rilevazione {
        final String operatore, geoname; final String[] valori;
        Rilevazione(String o, String g, String[] v) { operatore = o; geoname = g; valori = v; }
    }

    static class Valore {
        final int punteggio; final String nota;
        Valore(int p, String n) { punteggio = p; nota = n; }
    }

    // ---------------------------------------------------------------- archivio luoghi

    private static volatile List<Luogo> luoghi = Collections.emptyList();
    private static volatile Map<String, Luogo> perId = Collections.emptyMap();

    static boolean pronto() { return !luoghi.isEmpty(); }
    static int numeroLuoghi() { return luoghi.size(); }
    static Luogo luogo(String id) { return perId.get(id); }

    /** Carica l'intero archivio dei luoghi in memoria (da chiamare fuori dall'EDT). */
    static int carica() throws IOException {
        List<Luogo> l = new ArrayList<>(150_000);
        Map<String, Luogo> m = new HashMap<>(300_000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Files.newInputStream(F_GEO), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] d = line.split(SEP, -1);
                if (d.length < 6 || !d[0].trim().matches("\\d+")) continue; // salta intestazione e righe malformate
                double lat = Double.NaN, lon = Double.NaN;
                try {
                    String[] c = d[5].split(",");
                    lat = Double.parseDouble(c[0].trim());
                    lon = Double.parseDouble(c[1].trim());
                } catch (Exception ignore) { /* coordinate non valide */ }
                Luogo x = new Luogo(d[0].trim(), d[1], d[2], d[3], d[4], d[5], lat, lon);
                l.add(x);
                m.put(x.id, x);
            }
        }
        perId = m;
        luoghi = l;
        return l.size();
    }

    static String norm(String s) {
        return Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Ricerca per denominazione (anche parziale, senza accenti) e stato (nome o codice). */
    static List<Risultato> cercaNome(String nome, String stato) {
        String n = norm(nome), s = norm(stato);
        List<Risultato> out = new ArrayList<>();
        for (Luogo l : luoghi) {
            if (!n.isEmpty() && !l.chiave.contains(n)) continue;
            if (!s.isEmpty() && !(norm(l.paese).contains(s) || l.codice.equalsIgnoreCase(s.trim()))) continue;
            out.add(new Risultato(l, Double.NaN));
        }
        out.sort(Comparator.<Risultato>comparingInt(r -> {
            String k = norm(r.luogo.nome);
            return k.equals(n) ? 0 : k.startsWith(n) ? 1 : 2;
        }).thenComparing(r -> r.luogo.nome));
        return out.size() > 300 ? new ArrayList<>(out.subList(0, 300)) : out;
    }

    /** Accetta "42.35, -72.04", "42.35 -72.04" o "42.35;-72.04". */
    static double[] leggiCoordinate(String s) {
        try {
            String[] p = s.trim().split("[,;\\s]+");
            if (p.length != 2) return null;
            double la = Double.parseDouble(p[0]), lo = Double.parseDouble(p[1]);
            if (la < -90 || la > 90 || lo < -180 || lo > 180) return null;
            return new double[]{la, lo};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** I luoghi più vicini alle coordinate indicate. */
    static List<Risultato> cercaCoordinate(double lat, double lon, int max) {
        PriorityQueue<Risultato> heap = new PriorityQueue<>((a, b) -> Double.compare(b.km, a.km));
        for (Luogo l : luoghi) {
            if (Double.isNaN(l.lat)) continue;
            double km = distanzaKm(lat, lon, l.lat, l.lon);
            if (heap.size() < max) heap.add(new Risultato(l, km));
            else if (km < heap.peek().km) { heap.poll(); heap.add(new Risultato(l, km)); }
        }
        List<Risultato> out = new ArrayList<>(heap);
        out.sort(Comparator.comparingDouble(r -> r.km));
        return out;
    }

    private static double distanzaKm(double la1, double lo1, double la2, double lo2) {
        double dLa = Math.toRadians(la2 - la1), dLo = Math.toRadians(lo2 - lo1);
        double a = Math.sin(dLa / 2) * Math.sin(dLa / 2)
                + Math.cos(Math.toRadians(la1)) * Math.cos(Math.toRadians(la2)) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // ---------------------------------------------------------------- operatori

    static boolean contieneSep(String... campi) {
        for (String c : campi) if (c.contains(SEP) || c.contains("\n") || c.contains("\r")) return true;
        return false;
    }

    static Operatore login(String userId, String password) {
        for (String[] d : righe(F_OPERATORI))
            if (d.length >= 5 && d[3].equals(userId) && d[4].equals(password))
                return new Operatore(d[0], d[1], d[2], d[3], d[4]);
        return null;
    }

    /** @return null se la registrazione è riuscita, altrimenti il messaggio d'errore. */
    static String registra(String nomeCognome, String cf, String email, String userId, String password) {
        for (String[] d : righe(F_OPERATORI)) {
            if (d.length >= 5 && d[3].equalsIgnoreCase(userId)) return "Questo UserID è già in uso.";
            if (d.length >= 5 && d[1].equalsIgnoreCase(cf)) return "Esiste già un operatore con questo codice fiscale.";
        }
        try {
            aggiungi(F_OPERATORI, String.join(SEP, nomeCognome, cf, email, userId, password));
            return null;
        } catch (IOException e) {
            return "Impossibile salvare i dati (" + e.getMessage() + ").";
        }
    }

    // ---------------------------------------------------------------- centri

    static List<Centro> centri(String operatore) {
        List<Centro> out = new ArrayList<>();
        for (String[] d : righe(F_CENTRI)) {
            if (d.length >= 4 && d[3].equals(operatore)) {
                List<String> aree = new ArrayList<>();
                for (String a : d[2].split(",")) if (!a.trim().isEmpty()) aree.add(a.trim());
                out.add(new Centro(d[0], d[1], aree, d[3]));
            }
        }
        return out;
    }

    static boolean salvaCentro(String nome, String indirizzo, List<String> idAree, String operatore) {
        try {
            aggiungi(F_CENTRI, String.join(SEP, nome, indirizzo, String.join(",", idAree), operatore));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- parametri climatici

    static List<Rilevazione> rilevazioni(String geoname) {
        List<Rilevazione> out = new ArrayList<>();
        for (String[] d : righe(F_PARAMETRI)) {
            if (d.length >= 2 && d[1].equals(geoname)) out.add(da(d));
        }
        return out;
    }

    static Rilevazione rilevazione(String operatore, String geoname) {
        for (String[] d : righe(F_PARAMETRI))
            if (d.length >= 2 && d[0].equals(operatore) && d[1].equals(geoname)) return da(d);
        return null;
    }

    private static Rilevazione da(String[] d) {
        String[] v = new String[PARAMETRI.length];
        for (int i = 0; i < v.length; i++) v[i] = (i + 2 < d.length) ? d[i + 2] : "null";
        return new Rilevazione(d[0], d[1], v);
    }

    static boolean salvaRilevazione(String operatore, String geoname, String[] valori) {
        try {
            // stesso formato della versione a console: operatore;geoname;v1;...;v7;
            aggiungi(F_PARAMETRI, operatore + SEP + geoname + SEP + String.join(SEP, valori) + SEP);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Interpreta un valore del file: cerca un punteggio 1-5, il resto è la nota. */
    static Valore leggiValore(String raw) {
        if (raw == null || raw.trim().isEmpty() || raw.equals("null") || raw.equals("non specificato")) return new Valore(0, "");
        int punteggio = 0;
        List<String> note = new ArrayList<>();
        for (String t : raw.split(",")) {
            String x = t.trim();
            if (punteggio == 0 && x.matches("[1-5]")) punteggio = Integer.parseInt(x);
            else if (!x.isEmpty()) note.add(x);
        }
        return new Valore(punteggio, String.join(", ", note));
    }

    static String scriviValore(int punteggio, String nota) {
        return nota.isEmpty() ? String.valueOf(punteggio) : punteggio + "," + nota;
    }

    // ---------------------------------------------------------------- utilità file

    private static List<String[]> righe(Path p) {
        List<String[]> out = new ArrayList<>();
        if (!Files.exists(p)) return out;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Files.newInputStream(p), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) if (!line.trim().isEmpty()) out.add(line.split(SEP));
        } catch (IOException e) {
            e.printStackTrace();
        }
        return out;
    }

    private static void aggiungi(Path p, String riga) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(p, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(riga);
            w.newLine();
        }
    }
}
