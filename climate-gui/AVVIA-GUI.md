# Interfaccia grafica Climate Monitor

Nuovi file: `AppGui.java` (schermate), `Tema.java` (stile/componenti), `Dati.java` (lettura/scrittura CSV).
I file originali (Main, Ricerca, Accesso, ...) non sono stati modificati: la versione a console funziona ancora.

    javac *.java
    java AppGui          # interfaccia grafica
    java Main            # versione a console

Servono Java 11+ e i file CSV nella cartella da cui si lancia il programma
(`geonames-and-coordinates.csv`; gli altri tre vengono creati/riempiti automaticamente).
