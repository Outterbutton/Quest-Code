import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Quest-System für ein RPG.
 *
 * Quest-Fortschritt wird nur verändert, wenn die Spiel-Logik passende Ereignisse
 * meldet, z. B. quest.fortschrittErhoehen("Drachen", 1).
 * Die Verbindung zu Spieler, Inventar, Kampf und Welt erfolgt über
 * BelohnungsVerwalter bzw. durch Aufrufe aus diesen Spielklassen.
 */
public class Quest {

    // -----------------------------------------------------
    // ENUMS
    // -----------------------------------------------------

    public enum Kategorie {
        NORMAL, ITEM, MOB, ERKUNDUNG, NPC, DUNGEON,
        CRAFTING, FORTSCHRITT, SURVIVAL, STORY
    }

    public enum Status {
        VERFUEGBAR, ANGENOMMEN, AKTIV, PAUSIERT,
        ABGESCHLOSSEN, FEHLGESCHLAGEN
    }

    public enum Zielmodus { ALLE, EINES, MINDESTENS }

    public enum Schwierigkeit {
        SEHR_LEICHT, LEICHT, NORMAL, SCHWER, SEHR_SCHWER, LEGENDÄR
    }

    public enum ItemQuestTyp {
        FINDEN, BENUTZEN, HERSTELLEN, SAMMELN, ABGEBEN, VERBESSERN
    }

    public enum MobQuestTyp { BESIEGEN, MEHRERE_BESIEGEN, BOSS_BESIEGEN }

    public enum ErkundungsQuestTyp {
        ORT_ERREICHEN, ORTE_BESUCHEN, GEHEIMORT_FINDEN, ORT_UNTERSUCHEN
    }

    public enum NPCQuestTyp { FINDEN, SPRECHEN, ESKORTIEREN, RETTEN, BESCHUETZEN }

    public enum DungeonQuestTyp { BETRETEN, ABSCHLIESSEN }

    public enum CraftingQuestTyp { HERSTELLEN, MEHRFACH_HERSTELLEN }

    public enum FortschrittQuestTyp {
        LEVEL_ERREICHEN, XP_SAMMELN, GELD_SAMMELN, FAehigkeit_ERLERNEN
    }

    public enum SurvivalQuestTyp { UEBERLEBEN, OHNE_HEILUNG, WELLEN_UEBERLEBEN }

    public enum StoryQuestTyp {
        EREIGNIS_AUSLOESEN, ENTSCHEIDUNG_TREFFEN, QUESTREIHE_ABSCHLIESSEN
    }

    /**
     * Adapter zur Anbindung an die spätere Spieler-/Inventar-Klasse.
     * Die Quest kennt dadurch keine noch nicht vorhandenen Spieler-Methoden.
     */
    public interface BelohnungsVerwalter {
        void xpHinzufuegen(int xp);
        void geldHinzufuegen(int geld);
        void itemHinzufuegen(Object item);
    }

    // -----------------------------------------------------
    // ZIELE UND ZIELGRUPPEN
    // -----------------------------------------------------

    public static class QuestZiel {
        private final String name;
        private final String beschreibung;
        private final int benoetigt;
        private final boolean optional;
        private int fortschritt;

        public QuestZiel(String name, String beschreibung, int benoetigt) {
            this(name, beschreibung, benoetigt, false);
        }

        public QuestZiel(String name, String beschreibung, int benoetigt, boolean optional) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Der Zielname darf nicht leer sein.");
            }
            if (benoetigt <= 0) {
                throw new IllegalArgumentException("Der Zielwert muss größer als 0 sein.");
            }
            this.name = name;
            this.beschreibung = beschreibung == null ? "" : beschreibung;
            this.benoetigt = benoetigt;
            this.optional = optional;
        }

        public void fortschrittErhoehen(int menge) {
            if (menge <= 0) {
                throw new IllegalArgumentException("Die Fortschrittsmenge muss größer als 0 sein.");
            }
            fortschritt = (int) Math.min((long) benoetigt, (long) fortschritt + menge);
        }

        public void zuruecksetzen() { fortschritt = 0; }
        public boolean istErfuellt() { return fortschritt >= benoetigt; }
        public String getName() { return name; }
        public String getBeschreibung() { return beschreibung; }
        public int getBenoetigt() { return benoetigt; }
        public int getFortschritt() { return fortschritt; }
        public boolean istOptional() { return optional; }

        @Override
        public String toString() {
            return name + " (" + fortschritt + "/" + benoetigt + ")"
                    + (optional ? " [Optional]" : "");
        }
    }

    /**
     * Zielgruppen ermöglichen verschachtelte Bedingungen, z. B.:
     * "Besiege den Drachen UND (finde den Schlüssel ODER öffne das Portal)".
     */
    public static class ZielGruppe {
        private final Zielmodus modus;
        private final int mindestens;
        private final List<Object> elemente = new ArrayList<Object>();

        public ZielGruppe(Zielmodus modus) {
            this(modus, 1);
        }

        public ZielGruppe(Zielmodus modus, int mindestens) {
            if (modus == null) throw new IllegalArgumentException("Zielmodus darf nicht null sein.");
            if (modus == Zielmodus.MINDESTENS && mindestens <= 0) {
                throw new IllegalArgumentException("Mindestanzahl muss größer als 0 sein.");
            }
            this.modus = modus;
            this.mindestens = mindestens;
        }

        public ZielGruppe zielHinzufuegen(QuestZiel ziel) {
            if (ziel == null) throw new IllegalArgumentException("Ziel darf nicht null sein.");
            elemente.add(ziel);
            return this;
        }

        public ZielGruppe gruppeHinzufuegen(ZielGruppe gruppe) {
            if (gruppe == null || gruppe == this) {
                throw new IllegalArgumentException("Ungültige Zielgruppe.");
            }
            elemente.add(gruppe);
            return this;
        }

        private boolean istErfuellt() {
            int relevant = 0;
            int erledigt = 0;
            for (Object element : elemente) {
                boolean optional = element instanceof QuestZiel
                        && ((QuestZiel) element).istOptional();
                if (optional) continue;
                relevant++;
                boolean fertig = element instanceof QuestZiel
                        ? ((QuestZiel) element).istErfuellt()
                        : ((ZielGruppe) element).istErfuellt();
                if (fertig) erledigt++;
            }
            if (relevant == 0) return false;
            switch (modus) {
                case EINES: return erledigt >= 1;
                case MINDESTENS: return erledigt >= mindestens;
                case ALLE:
                default: return erledigt == relevant;
            }
        }

        private void zuruecksetzen() {
            for (Object element : elemente) {
                if (element instanceof QuestZiel) {
                    ((QuestZiel) element).zuruecksetzen();
                } else {
                    ((ZielGruppe) element).zuruecksetzen();
                }
            }
        }

        private void zieleSammeln(List<QuestZiel> liste) {
            for (Object element : elemente) {
                if (element instanceof QuestZiel) liste.add((QuestZiel) element);
                else ((ZielGruppe) element).zieleSammeln(liste);
            }
        }
    }

    // -----------------------------------------------------
    // VERWALTUNG UND FELDER
    // -----------------------------------------------------

    private static final List<Quest> questListe = new ArrayList<Quest>();
    private static Quest aktiveQuest;

    private final String titel;
    private String beschreibung;
    private final Kategorie kategorie;
    private final List<QuestZiel> ziele = new ArrayList<QuestZiel>();
    private final List<Quest> voraussetzungen = new ArrayList<Quest>();
    private ZielGruppe hauptZielGruppe = new ZielGruppe(Zielmodus.ALLE);

    private Status status = Status.VERFUEGBAR;
    private Schwierigkeit schwierigkeit = Schwierigkeit.NORMAL;
    private int belohnungXP;
    private int belohnungGeld;
    private final List<Object> belohnungsItems = new ArrayList<Object>();
    private boolean belohnungEingeloest;
    private boolean wiederholbar;
    private int maximaleWiederholungen;
    private int anzahlAbschluesse;
    private int zeitlimitSekunden;
    private int verstricheneSekunden;
    private String fehlerGrund = "";
    private Object zielObjekt;
    private String zielTyp;

    // -----------------------------------------------------
    // KONSTRUKTOREN
    // -----------------------------------------------------

    public Quest() { this("Unbenannte Quest", "", Kategorie.NORMAL); }

    public Quest(String titel, String beschreibung) {
        this(titel, beschreibung, Kategorie.NORMAL);
    }

    public Quest(String titel, String beschreibung, Kategorie kategorie) {
        if (titel == null || titel.trim().isEmpty()) {
            throw new IllegalArgumentException("Der Questtitel darf nicht leer sein.");
        }
        this.titel = titel;
        this.beschreibung = beschreibung == null ? "" : beschreibung;
        this.kategorie = Objects.requireNonNull(kategorie, "Kategorie darf nicht null sein.");
        questListe.add(this);
    }

    public Quest(String titel, String beschreibung, Kategorie kategorie,
                 Zielmodus modus, List<QuestZiel> ziele) {
        this(titel, beschreibung, kategorie);
        if (modus == null) throw new IllegalArgumentException("Zielmodus darf nicht null sein.");
        hauptZielGruppe = new ZielGruppe(modus);
        if (ziele != null) {
            for (QuestZiel ziel : ziele) {
                if (ziel == null) throw new IllegalArgumentException("Ziel darf nicht null sein.");
                this.ziele.add(ziel);
                hauptZielGruppe.zielHinzufuegen(ziel);
            }
        }
    }

    // Bestehende typisierte Konstruktoren bleiben als Einstiegshilfen erhalten.
    public Quest(Item item, ItemQuestTyp typ) {
        this("Item-Quest", "Aufgabe: " + typ, Kategorie.ITEM);
        spezialZiel(item, String.valueOf(typ), "Item-Aufgabe", 1);
    }

    public Quest(Item item, int anzahl, ItemQuestTyp typ) {
        this("Item-Quest", "Aufgabe: " + typ, Kategorie.ITEM);
        spezialZiel(item, String.valueOf(typ), "Item-Aufgabe", anzahl);
    }

    public Quest(Item item, NPC npc, ItemQuestTyp typ) {
        this("Item-Übergabe", "Aufgabe: " + typ, Kategorie.ITEM);
        spezialZiel(item, String.valueOf(typ), "Item-Aufgabe", 1);
        zielObjekt = item;
    }

    public Quest(Mob mob, MobQuestTyp typ) {
        this("Kampf-Quest", "Aufgabe: " + typ, Kategorie.MOB);
        spezialZiel(mob, String.valueOf(typ), "Gegner besiegen", 1);
    }

    public Quest(Mob mob, int anzahl, MobQuestTyp typ) {
        this("Kampf-Quest", "Aufgabe: " + typ, Kategorie.MOB);
        spezialZiel(mob, String.valueOf(typ), "Gegner besiegen", anzahl);
    }

    public Quest(int x, int y) {
        this("Erkundungsquest", "Erreiche die Koordinaten " + x + ", " + y, Kategorie.ERKUNDUNG);
        zielTyp = "ORT_ERREICHEN";
        zielHinzufuegen(new QuestZiel("Ort erreichen", "X=" + x + ", Y=" + y, 1));
    }

    public Quest(int x, int y, ErkundungsQuestTyp typ) {
        this("Erkundungsquest", "Aufgabe: " + typ, Kategorie.ERKUNDUNG);
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Erkundungsziel", "X=" + x + ", Y=" + y, 1));
    }

    public Quest(int[][] koordinaten, ErkundungsQuestTyp typ) {
        this("Erkundungsquest", "Aufgabe: " + typ, Kategorie.ERKUNDUNG);
        if (koordinaten == null || koordinaten.length == 0) {
            throw new IllegalArgumentException("Koordinaten dürfen nicht leer sein.");
        }
        int[][] kopie = new int[koordinaten.length][];
        for (int i = 0; i < koordinaten.length; i++) {
            if (koordinaten[i] == null || koordinaten[i].length < 2) {
                throw new IllegalArgumentException("Jeder Koordinateneintrag braucht x und y.");
            }
            kopie[i] = koordinaten[i].clone();
        }
        zielObjekt = kopie;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Orte besuchen", "Besuche die vorgegebenen Orte", kopie.length));
    }

    public Quest(NPC npc, NPCQuestTyp typ) {
        this("NPC-Quest", "Aufgabe: " + typ, Kategorie.NPC);
        spezialZiel(npc, String.valueOf(typ), "NPC-Aufgabe", 1);
    }

    public Quest(NPC npc, int x, int y, NPCQuestTyp typ) {
        this("NPC-Quest", "Aufgabe: " + typ, Kategorie.NPC);
        zielObjekt = npc;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("NPC-Aufgabe", "Zielkoordinaten: " + x + ", " + y, 1));
    }

    public Quest(Dungeon dungeon, DungeonQuestTyp typ) {
        this("Dungeon-Quest", "Aufgabe: " + typ, Kategorie.DUNGEON);
        spezialZiel(dungeon, String.valueOf(typ), "Dungeon-Aufgabe", 1);
    }

    public Quest(Rezept rezept, int anzahl, CraftingQuestTyp typ) {
        this("Crafting-Quest", "Aufgabe: " + typ, Kategorie.CRAFTING);
        spezialZiel(rezept, String.valueOf(typ), "Herstellen", anzahl);
    }

    public Quest(int wert, FortschrittQuestTyp typ) {
        this("Fortschrittsquest", "Aufgabe: " + typ, Kategorie.FORTSCHRITT);
        spezialZiel(null, String.valueOf(typ), "Fortschritt erreichen", wert);
    }

    public Quest(Region region, int dauer, SurvivalQuestTyp typ) {
        this("Survival-Quest", "Überlebe in der vorgegebenen Region", Kategorie.SURVIVAL);
        if (dauer <= 0) throw new IllegalArgumentException("Dauer muss größer als 0 sein.");
        spezialZiel(region, String.valueOf(typ), "Überleben", dauer);
        zeitlimitSekunden = dauer;
    }

    public Quest(String beschreibung, StoryQuestTyp typ) {
        this("Story-Quest", beschreibung, Kategorie.STORY);
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Story-Ziel", beschreibung, 1));
    }

    private void spezialZiel(Object objekt, String typ, String name, int benoetigt) {
        zielObjekt = objekt;
        zielTyp = typ;
        zielHinzufuegen(new QuestZiel(name, "Aufgabe: " + typ, benoetigt));
    }

    // -----------------------------------------------------
    // ANNEHMEN, AKTIVIEREN, PAUSIEREN, ABBRECHEN
    // -----------------------------------------------------

    public boolean questAnnehmen() {
        if (status != Status.VERFUEGBAR || !voraussetzungenErfuellt()) return false;
        status = Status.ANGENOMMEN;
        return true;
    }

    public boolean aktivieren() {
        if (status == Status.ABGESCHLOSSEN || status == Status.FEHLGESCHLAGEN
                || !voraussetzungenErfuellt()) return false;

        if (status == Status.VERFUEGBAR && !questAnnehmen()) return false;

        if (aktiveQuest != null && aktiveQuest != this
                && aktiveQuest.status == Status.AKTIV) {
            aktiveQuest.status = Status.PAUSIERT;
        }
        aktiveQuest = this;
        status = Status.AKTIV;
        return true;
    }

    public boolean pausieren() {
        if (status != Status.AKTIV || aktiveQuest != this) return false;
        status = Status.PAUSIERT;
        aktiveQuest = null;
        return true;
    }

    public boolean fortsetzen() { return aktivieren(); }

    public boolean questAbbrechen(String grund) {
        if (status == Status.ABGESCHLOSSEN || status == Status.FEHLGESCHLAGEN) return false;
        status = Status.FEHLGESCHLAGEN;
        fehlerGrund = grund == null ? "Quest abgebrochen." : grund;
        if (aktiveQuest == this) aktiveQuest = null;
        return true;
    }

    public boolean questAbbrechen() { return questAbbrechen("Vom Spieler abgebrochen."); }

    public static boolean questWechseln(int index) {
        if (index < 0 || index >= questListe.size()) return false;
        return questListe.get(index).aktivieren();
    }

    public static boolean questWechseln(Quest quest) {
        return quest != null && questListe.contains(quest) && quest.aktivieren();
    }

    // -----------------------------------------------------
    // ZIELE UND FORTSCHRITT
    // -----------------------------------------------------

    public void zielHinzufuegen(QuestZiel ziel) {
        if (ziel == null) throw new IllegalArgumentException("Ziel darf nicht null sein.");
        if (status == Status.ABGESCHLOSSEN || status == Status.FEHLGESCHLAGEN) {
            throw new IllegalStateException("Eine beendete Quest kann nicht verändert werden.");
        }
        ziele.add(ziel);
        hauptZielGruppe.zielHinzufuegen(ziel);
    }

    public ZielGruppe neueZielGruppe(Zielmodus modus) {
        return new ZielGruppe(modus);
    }

    public void zielGruppeHinzufuegen(ZielGruppe gruppe) {
        if (gruppe == null) throw new IllegalArgumentException("Zielgruppe darf nicht null sein.");
        hauptZielGruppe.gruppeHinzufuegen(gruppe);
        gruppe.zieleSammeln(ziele);
    }

    public boolean fortschrittErhoehen(int zielIndex, int menge) {
        if (status != Status.AKTIV || zielIndex < 0 || zielIndex >= ziele.size()) return false;
        ziele.get(zielIndex).fortschrittErhoehen(menge);
        pruefen();
        return true;
    }

    public boolean fortschrittErhoehen(String zielName, int menge) {
        if (zielName == null) return false;
        for (int i = 0; i < ziele.size(); i++) {
            if (ziele.get(i).getName().equalsIgnoreCase(zielName)) {
                return fortschrittErhoehen(i, menge);
            }
        }
        return false;
    }

    public boolean zielErfuellen(int index) {
        if (status != Status.AKTIV || index < 0 || index >= ziele.size()) return false;
        QuestZiel ziel = ziele.get(index);
        if (!ziel.istErfuellt()) ziel.fortschrittErhoehen(ziel.getBenoetigt() - ziel.getFortschritt());
        pruefen();
        return true;
    }

    public boolean pruefen() {
        if (status == Status.ABGESCHLOSSEN) return true;
        if (status != Status.AKTIV || ziele.isEmpty()) return false;
        if (hauptZielGruppe.istErfuellt()) {
            abschliessen();
            return true;
        }
        return false;
    }

    private void abschliessen() {
        if (status == Status.ABGESCHLOSSEN) return;
        status = Status.ABGESCHLOSSEN;
        anzahlAbschluesse++;
        if (aktiveQuest == this) aktiveQuest = null;
    }

    public int getGesamtFortschrittProzent() {
        if (ziele.isEmpty()) return 0;
        long benoetigt = 0;
        long fortschritt = 0;
        for (QuestZiel ziel : ziele) {
            if (!ziel.istOptional()) {
                benoetigt += ziel.getBenoetigt();
                fortschritt += ziel.getFortschritt();
            }
        }
        if (benoetigt == 0) return 0;
        return (int) Math.min(100, fortschritt * 100 / benoetigt);
    }

    public List<QuestZiel> getErfuellteZiele() {
        List<QuestZiel> ergebnis = new ArrayList<QuestZiel>();
        for (QuestZiel ziel : ziele) if (ziel.istErfuellt()) ergebnis.add(ziel);
        return Collections.unmodifiableList(ergebnis);
    }

    public List<QuestZiel> getOffeneZiele() {
        List<QuestZiel> ergebnis = new ArrayList<QuestZiel>();
        for (QuestZiel ziel : ziele) if (!ziel.istErfuellt()) ergebnis.add(ziel);
        return Collections.unmodifiableList(ergebnis);
    }

    // -----------------------------------------------------
    // ZEIT UND FEHLSCHLAGEN
    // -----------------------------------------------------

    /** Aufruf durch die Spielschleife; nur die aktive Quest zählt Zeit. */
    public void zeitAktualisieren(int sekunden) {
        if (status != Status.AKTIV || aktiveQuest != this || sekunden <= 0) return;
        verstricheneSekunden = (int) Math.min(Integer.MAX_VALUE,
                (long) verstricheneSekunden + sekunden);
        if (zeitlimitSekunden > 0 && verstricheneSekunden >= zeitlimitSekunden) {
            questAbbrechen("Zeitlimit überschritten.");
        }
    }

    public void zeitlimitSetzen(int sekunden) {
        if (sekunden < 0) throw new IllegalArgumentException("Zeitlimit darf nicht negativ sein.");
        zeitlimitSekunden = sekunden;
    }

    // -----------------------------------------------------
    // VORAUSSETZUNGEN UND QUESTKETTEN
    // -----------------------------------------------------

    public void voraussetzungHinzufuegen(Quest voraussetzung) {
        if (voraussetzung == null || voraussetzung == this) {
            throw new IllegalArgumentException("Ungültige Quest-Voraussetzung.");
        }
        if (voraussetzung.hatVoraussetzung(this)) {
            throw new IllegalArgumentException("Diese Voraussetzung würde einen Quest-Zyklus erzeugen.");
        }
        if (!voraussetzungen.contains(voraussetzung)) voraussetzungen.add(voraussetzung);
    }

    private boolean hatVoraussetzung(Quest gesucht) {
        if (this == gesucht) return true;
        for (Quest voraussetzung : voraussetzungen) {
            if (voraussetzung.hatVoraussetzung(gesucht)) return true;
        }
        return false;
    }

    public boolean voraussetzungenErfuellt() {
        for (Quest quest : voraussetzungen) {
            if (quest.status != Status.ABGESCHLOSSEN) return false;
        }
        return true;
    }

    // -----------------------------------------------------
    // BELOHNUNGEN
    // -----------------------------------------------------

    public void belohnungXPSetzen(int xp) {
        if (xp < 0) throw new IllegalArgumentException("XP dürfen nicht negativ sein.");
        belohnungXP = xp;
    }

    public void belohnungGeldSetzen(int geld) {
        if (geld < 0) throw new IllegalArgumentException("Geld darf nicht negativ sein.");
        belohnungGeld = geld;
    }

    public void belohnungsItemHinzufuegen(Object item) {
        if (item == null) throw new IllegalArgumentException("Belohnungsitem darf nicht null sein.");
        belohnungsItems.add(item);
    }

    /** Auszahlung ist nur nach Abschluss und genau einmal pro Durchlauf möglich. */
    public boolean belohnungAuszahlen(BelohnungsVerwalter empfaenger) {
        if (empfaenger == null) throw new IllegalArgumentException("Empfänger darf nicht null sein.");
        if (status != Status.ABGESCHLOSSEN || belohnungEingeloest) return false;

        empfaenger.xpHinzufuegen(belohnungXP);
        empfaenger.geldHinzufuegen(belohnungGeld);
        for (Object item : belohnungsItems) empfaenger.itemHinzufuegen(item);
        belohnungEingeloest = true;
        return true;
    }

    // -----------------------------------------------------
    // WIEDERHOLBARKEIT
    // -----------------------------------------------------

    public void wiederholbarSetzen(boolean wiederholbar) {
        this.wiederholbar = wiederholbar;
        if (wiederholbar && maximaleWiederholungen == 0) maximaleWiederholungen = -1;
        if (!wiederholbar) maximaleWiederholungen = 0;
    }

    /** -1 bedeutet unbegrenzt; 0 bedeutet keine Wiederholung. */
    public void maximaleWiederholungenSetzen(int anzahl) {
        if (anzahl < -1) throw new IllegalArgumentException("Wert muss -1 oder größer sein.");
        maximaleWiederholungen = anzahl;
        wiederholbar = anzahl != 0;
    }

    public boolean questWiederholen() {
        if (!wiederholbar || (status != Status.ABGESCHLOSSEN
                && status != Status.FEHLGESCHLAGEN)) return false;
        if (maximaleWiederholungen != -1 && anzahlAbschluesse >= maximaleWiederholungen) {
            return false;
        }
        hauptZielGruppe.zuruecksetzen();
        status = Status.VERFUEGBAR;
        verstricheneSekunden = 0;
        fehlerGrund = "";
        belohnungEingeloest = false;
        return true;
    }

    // -----------------------------------------------------
    // QUESTLOG UND ANZEIGE
    // -----------------------------------------------------

    public void anzeigen() {
        System.out.println("----------------------------------");
        System.out.println(titel + " [" + status + "]");
        System.out.println(beschreibung);
        System.out.println("Kategorie: " + kategorie + " | Schwierigkeit: " + schwierigkeit);
        System.out.println("Fortschritt: " + getGesamtFortschrittProzent() + "%");
        for (QuestZiel ziel : ziele) System.out.println("- " + ziel);
        System.out.println("Belohnung: " + belohnungXP + " XP, " + belohnungGeld + " Geld");
        if (zeitlimitSekunden > 0) {
            System.out.println("Zeit: " + verstricheneSekunden + "/" + zeitlimitSekunden + " Sekunden");
        }
        if (!fehlerGrund.isEmpty()) System.out.println("Beendet: " + fehlerGrund);
        System.out.println("----------------------------------");
    }

    public static void questLogAnzeigen() {
        System.out.println("========== QUESTLOG ==========");
        for (int i = 0; i < questListe.size(); i++) {
            System.out.println("Quest Nummer: " + i);
            questListe.get(i).anzeigen();
        }
        System.out.println("========== ENDE ==========");
    }

    public static void aktiveQuestAnzeigen() {
        if (aktiveQuest == null) System.out.println("Keine aktive Quest.");
        else aktiveQuest.anzeigen();
    }

    public static List<Quest> getQuestListe() {
        return Collections.unmodifiableList(questListe);
    }

    public static Quest getAktiveQuest() { return aktiveQuest; }

    public static List<Quest> getQuestsNachStatus(Status status) {
        List<Quest> ergebnis = new ArrayList<Quest>();
        for (Quest quest : questListe) if (quest.status == status) ergebnis.add(quest);
        return Collections.unmodifiableList(ergebnis);
    }

    public static boolean questEntfernen(Quest quest) {
        if (quest == null || !questListe.contains(quest)) return false;
        if (aktiveQuest == quest) aktiveQuest = null;
        questListe.remove(quest);
        return true;
    }

    /** Vollständiger Reset für einen neuen Spielstand oder automatisierte Tests. */
    public static void questVerwaltungZuruecksetzen() {
        for (Quest quest : questListe) {
            quest.status = Status.VERFUEGBAR;
            quest.hauptZielGruppe.zuruecksetzen();
            quest.verstricheneSekunden = 0;
            quest.belohnungEingeloest = false;
            quest.fehlerGrund = "";
            quest.anzahlAbschluesse = 0;
        }
        aktiveQuest = null;
        questListe.clear();
    }

    // -----------------------------------------------------
    // EINSTELLUNGEN
    // -----------------------------------------------------

    public void beschreibungSetzen(String beschreibung) {
        this.beschreibung = beschreibung == null ? "" : beschreibung;
    }

    public void schwierigkeitSetzen(Schwierigkeit schwierigkeit) {
        this.schwierigkeit = Objects.requireNonNull(schwierigkeit);
    }

    // -----------------------------------------------------
    // GETTER
    // -----------------------------------------------------

    public String getTitel() { return titel; }
    public String getBeschreibung() { return beschreibung; }
    public Kategorie getKategorie() { return kategorie; }
    public Status getStatus() { return status; }
    public Schwierigkeit getSchwierigkeit() { return schwierigkeit; }
    public List<QuestZiel> getZiele() { return Collections.unmodifiableList(ziele); }
    public List<Quest> getVoraussetzungen() { return Collections.unmodifiableList(voraussetzungen); }
    public int getBelohnungXP() { return belohnungXP; }
    public int getBelohnungGeld() { return belohnungGeld; }
    public List<Object> getBelohnungsItems() { return Collections.unmodifiableList(belohnungsItems); }
    public boolean istWiederholbar() { return wiederholbar; }
    public int getMaximaleWiederholungen() { return maximaleWiederholungen; }
    public int getAnzahlAbschluesse() { return anzahlAbschluesse; }
    public int getZeitlimitSekunden() { return zeitlimitSekunden; }
    public int getVerstricheneSekunden() { return verstricheneSekunden; }
    public String getFehlerGrund() { return fehlerGrund; }
    public Object getZielObjekt() { return zielObjekt; }
    public String getZielTyp() { return zielTyp; }
    public boolean istAbgeschlossen() { return status == Status.ABGESCHLOSSEN; }
    public boolean istBelohnungEingeloest() { return belohnungEingeloest; }
}
