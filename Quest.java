import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Zentrale Quest-Klasse.
 *
 * Eine Quest kann mehrere Ziele besitzen. Ihr Fortschritt wird unabhängig
 * vom Spieler gespeichert und bleibt beim Wechsel der aktiven Quest erhalten.
 *
 * Hinweis zur Integration:
 * Die typisierten Alt-Konstruktoren benötigen die jeweiligen Spielklassen
 * (Item, Mob, NPC, Dungeon, Rezept und Region). Die eigentliche
 * Fortschrittsmeldung erfolgt über fortschrittErhoehen() oder zielErfuellen().
 */
public class Quest {

    // =====================================================
    // ENUMS
    // =====================================================

    public enum Kategorie {
        NORMAL, ITEM, MOB, ERKUNDUNG, NPC, DUNGEON,
        CRAFTING, FORTSCHRITT, SURVIVAL, STORY
    }

    public enum Status {
        VERFUEGBAR, ANGENOMMEN, AKTIV, PAUSIERT,
        ABGESCHLOSSEN, FEHLGESCHLAGEN
    }

    /** Legt fest, wie die Pflichtziele ausgewertet werden. */
    public enum Zielmodus {
        ALLE,             // Alle Pflichtziele müssen erfüllt sein.
        EINES,            // Mindestens ein Pflichtziel muss erfüllt sein.
        MINDESTENS        // Eine festgelegte Anzahl muss erfüllt sein.
    }

    public enum Schwierigkeit {
        SEHR_LEICHT, LEICHT, NORMAL, SCHWER, SEHR_SCHWER, LEGENDÄR
    }

    public enum ItemQuestTyp {
        FINDEN, BENUTZEN, HERSTELLEN, SAMMELN, ABGEBEN, VERBESSERN
    }

    public enum MobQuestTyp {
        BESIEGEN, MEHRERE_BESIEGEN, BOSS_BESIEGEN
    }

    public enum ErkundungsQuestTyp {
        ORT_ERREICHEN, ORTE_BESUCHEN, GEHEIMORT_FINDEN, ORT_UNTERSUCHEN
    }

    public enum NPCQuestTyp {
        FINDEN, SPRECHEN, ESKORTIEREN, RETTEN, BESCHUETZEN
    }

    public enum DungeonQuestTyp {
        BETRETEN, ABSCHLIESSEN
    }

    public enum CraftingQuestTyp {
        HERSTELLEN, MEHRFACH_HERSTELLEN
    }

    public enum FortschrittQuestTyp {
        LEVEL_ERREICHEN, XP_SAMMELN, GELD_SAMMELN, FAehigkeit_ERLERNEN
    }

    public enum SurvivalQuestTyp {
        UEBERLEBEN, OHNE_HEILUNG, WELLEN_UEBERLEBEN
    }

    public enum StoryQuestTyp {
        EREIGNIS_AUSLOESEN, ENTSCHEIDUNG_TREFFEN, QUESTREIHE_ABSCHLIESSEN
    }

    // =====================================================
    // QUEST-ZIEL
    // =====================================================

    /**
     * Ein einzelnes Teilziel einer Quest.
     * benoetigt gibt an, wie oft das Ziel erfüllt werden muss.
     */
    public static class QuestZiel {
        private final String name;
        private final String beschreibung;
        private final int benoetigt;
        private final boolean optional;
        private int fortschritt;

        public QuestZiel(String name, String beschreibung, int benoetigt) {
            this(name, beschreibung, benoetigt, false);
        }

        public QuestZiel(String name, String beschreibung,
                         int benoetigt, boolean optional) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Der Zielname darf nicht leer sein.");
            }
            if (benoetigt <= 0) {
                throw new IllegalArgumentException("Der benötigte Fortschritt muss größer als 0 sein.");
            }

            this.name = name;
            this.beschreibung = beschreibung == null ? "" : beschreibung;
            this.benoetigt = benoetigt;
            this.optional = optional;
            this.fortschritt = 0;
        }

        public void fortschrittErhoehen(int menge) {
            if (menge <= 0) {
                throw new IllegalArgumentException("Die Fortschrittsmenge muss größer als 0 sein.");
            }
            fortschritt = Math.min(benoetigt, fortschritt + menge);
        }

        public void zuruecksetzen() {
            fortschritt = 0;
        }

        public boolean istErfuellt() {
            return fortschritt >= benoetigt;
        }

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

    // =====================================================
    // ZENTRALE VERWALTUNG
    // =====================================================

    private static final List<Quest> questListe = new ArrayList<Quest>();
    private static Quest aktiveQuest;

    // =====================================================
    // QUEST-EIGENSCHAFTEN
    // =====================================================

    private final String titel;
    private String beschreibung;
    private final Kategorie kategorie;
    private final List<QuestZiel> ziele = new ArrayList<QuestZiel>();
    private final List<Quest> voraussetzungen = new ArrayList<Quest>();

    private Status status = Status.VERFUEGBAR;
    private Zielmodus zielmodus = Zielmodus.ALLE;
    private Schwierigkeit schwierigkeit = Schwierigkeit.NORMAL;
    private int mindestensErfuellteZiele = 1;

    private int belohnungXP;
    private int belohnungGeld;
    private final List<Object> belohnungsItems = new ArrayList<Object>();

    private boolean wiederholbar;
    private int zeitlimitSekunden;
    private int verstricheneSekunden;

    // Optionales Zielobjekt für die spezialisierten Quest-Konstruktoren.
    private Object zielObjekt;
    private String zielTyp;

    // =====================================================
    // ALLGEMEINE KONSTRUKTOREN
    // =====================================================

    public Quest() {
        this("Unbenannte Quest", "", Kategorie.NORMAL);
    }

    public Quest(String titel, String beschreibung) {
        this(titel, beschreibung, Kategorie.NORMAL);
    }

    public Quest(String titel, String beschreibung, Kategorie kategorie) {
        if (titel == null || titel.trim().isEmpty()) {
            throw new IllegalArgumentException("Der Questtitel darf nicht leer sein.");
        }
        this.titel = titel;
        this.beschreibung = beschreibung == null ? "" : beschreibung;
        this.kategorie = Objects.requireNonNull(kategorie, "Die Kategorie darf nicht null sein.");
        registrieren();
    }

    /**
     * Komfort-Konstruktor für Quests mit mehreren Zielen.
     * Die Ziele können anschließend über zielHinzufuegen() ergänzt werden.
     */
    public Quest(String titel, String beschreibung, Kategorie kategorie,
                 Zielmodus zielmodus, List<QuestZiel> ziele) {
        this(titel, beschreibung, kategorie);
        this.zielmodusSetzen(zielmodus);
        if (ziele != null) {
            for (QuestZiel ziel : ziele) {
                zielHinzufuegen(ziel);
            }
        }
    }

    // =====================================================
    // SPEZIALISIERTE KONSTRUKTOREN (KOMPATIBILITÄT)
    // =====================================================

    public Quest(Item gegenstand, ItemQuestTyp typ) {
        this("Item-Quest", "Aufgabe: " + typ, Kategorie.ITEM);
        zielObjekt = gegenstand;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Item-Aufgabe", "Aufgabe: " + typ, 1));
    }

    public Quest(Item gegenstand, int anzahl, ItemQuestTyp typ) {
        this("Item-Quest", "Aufgabe: " + typ, Kategorie.ITEM);
        zielObjekt = gegenstand;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Item-Aufgabe", "Aufgabe: " + typ, anzahl));
    }

    public Quest(Item gegenstand, NPC npc, ItemQuestTyp typ) {
        this("Item-Übergabe", "Aufgabe: " + typ, Kategorie.ITEM);
        zielObjekt = gegenstand;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Item-Aufgabe", "Aufgabe: " + typ, 1));
    }

    public Quest(Mob gegner, MobQuestTyp typ) {
        this("Kampf-Quest", "Aufgabe: " + typ, Kategorie.MOB);
        zielObjekt = gegner;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Gegner besiegen", "Besiege das Ziel", 1));
    }

    public Quest(Mob gegner, int anzahl, MobQuestTyp typ) {
        this("Kampf-Quest", "Aufgabe: " + typ, Kategorie.MOB);
        zielObjekt = gegner;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Gegner besiegen", "Besiege die benötigte Anzahl", anzahl));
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
        zielObjekt = koordinaten;
        zielTyp = String.valueOf(typ);
        int anzahl = koordinaten == null ? 1 : koordinaten.length;
        zielHinzufuegen(new QuestZiel("Orte besuchen", "Besuche die vorgegebenen Orte", anzahl));
    }

    public Quest(NPC npc, NPCQuestTyp typ) {
        this("NPC-Quest", "Aufgabe: " + typ, Kategorie.NPC);
        zielObjekt = npc;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("NPC-Aufgabe", "Aufgabe: " + typ, 1));
    }

    public Quest(NPC npc, int x, int y, NPCQuestTyp typ) {
        this("NPC-Quest", "Aufgabe: " + typ, Kategorie.NPC);
        zielObjekt = npc;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("NPC-Aufgabe", "Zielkoordinaten: " + x + ", " + y, 1));
    }

    public Quest(Dungeon dungeon, DungeonQuestTyp typ) {
        this("Dungeon-Quest", "Aufgabe: " + typ, Kategorie.DUNGEON);
        zielObjekt = dungeon;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Dungeon-Aufgabe", "Aufgabe: " + typ, 1));
    }

    public Quest(Rezept rezept, int anzahl, CraftingQuestTyp typ) {
        this("Crafting-Quest", "Aufgabe: " + typ, Kategorie.CRAFTING);
        zielObjekt = rezept;
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Herstellen", "Stelle das Rezept her", anzahl));
    }

    public Quest(int wert, FortschrittQuestTyp typ) {
        this("Fortschrittsquest", "Aufgabe: " + typ, Kategorie.FORTSCHRITT);
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Fortschritt erreichen", "Erreiche den Zielwert", wert));
    }

    public Quest(Region region, int dauer, SurvivalQuestTyp typ) {
        this("Survival-Quest", "Überlebe in der vorgegebenen Region", Kategorie.SURVIVAL);
        zielObjekt = region;
        zielTyp = String.valueOf(typ);
        zeitlimitSekunden = dauer;
        zielHinzufuegen(new QuestZiel("Überleben", "Überstehe die geforderte Zeit", dauer));
    }

    public Quest(String beschreibung, StoryQuestTyp typ) {
        this("Story-Quest", beschreibung, Kategorie.STORY);
        zielTyp = String.valueOf(typ);
        zielHinzufuegen(new QuestZiel("Story-Ziel", beschreibung, 1));
    }

    // =====================================================
    // REGISTRIERUNG UND AKTIVIERUNG
    // =====================================================

    private void registrieren() {
        questListe.add(this);
        // Absichtlich keine automatische Aktivierung.
    }

    /** Aktiviert diese Quest. Eine andere aktive Quest wird pausiert. */
    public boolean aktivieren() {
        if (status == Status.ABGESCHLOSSEN || status == Status.FEHLGESCHLAGEN) {
            return false;
        }
        if (!voraussetzungenErfuellt()) {
            return false;
        }

        if (aktiveQuest != null && aktiveQuest != this
                && aktiveQuest.status == Status.AKTIV) {
            aktiveQuest.status = Status.PAUSIERT;
        }

        aktiveQuest = this;
        status = Status.AKTIV;
        pruefen();
        return true;
    }

    public void deaktivieren() {
        if (aktiveQuest == this) {
            aktiveQuest = null;
        }
        if (status == Status.AKTIV) {
            status = Status.PAUSIERT;
        }
    }

    public static boolean questWechseln(int nummer) {
        if (nummer < 0 || nummer >= questListe.size()) {
            return false;
        }
        return questListe.get(nummer).aktivieren();
    }

    public static Quest getAktiveQuest() {
        return aktiveQuest;
    }

    // =====================================================
    // ZIELE UND FORTSCHRITT
    // =====================================================

    public void zielHinzufuegen(QuestZiel ziel) {
        if (ziel == null) {
            throw new IllegalArgumentException("Ein Questziel darf nicht null sein.");
        }
        if (status == Status.ABGESCHLOSSEN) {
            throw new IllegalStateException("Abgeschlossene Quests können nicht verändert werden.");
        }
        ziele.add(ziel);
        pruefen();
    }

    public boolean fortschrittErhoehen(int zielIndex, int menge) {
        if (status != Status.AKTIV || zielIndex < 0 || zielIndex >= ziele.size()) {
            return false;
        }
        ziele.get(zielIndex).fortschrittErhoehen(menge);
        pruefen();
        return true;
    }

    public boolean fortschrittErhoehen(String zielName, int menge) {
        if (zielName == null) {
            return false;
        }
        for (int i = 0; i < ziele.size(); i++) {
            if (ziele.get(i).getName().equalsIgnoreCase(zielName)) {
                return fortschrittErhoehen(i, menge);
            }
        }
        return false;
    }

    public boolean zielErfuellen(int zielIndex) {
        if (status != Status.AKTIV || zielIndex < 0 || zielIndex >= ziele.size()) {
            return false;
        }
        QuestZiel ziel = ziele.get(zielIndex);
        ziel.fortschrittErhoehen(ziel.getBenoetigt());
        pruefen();
        return true;
    }

    /** Prüft die Zielbedingungen und schließt die Quest bei Erfolg ab. */
    public boolean pruefen() {
        if (status == Status.ABGESCHLOSSEN || status == Status.FEHLGESCHLAGEN
                || ziele.isEmpty()) {
            return status == Status.ABGESCHLOSSEN;
        }

        int pflichtziele = 0;
        int erfuelltePflichtziele = 0;

        for (QuestZiel ziel : ziele) {
            if (!ziel.istOptional()) {
                pflichtziele++;
                if (ziel.istErfuellt()) {
                    erfuelltePflichtziele++;
                }
            }
        }

        // Nur optionale Ziele: Die Quest gilt als erfüllt, sobald alle
        // Pflichtziele (also keine) erfüllt sind.
        boolean erledigt;
        switch (zielmodus) {
            case EINES:
                erledigt = pflichtziele > 0 && erfuelltePflichtziele >= 1;
                break;
            case MINDESTENS:
                erledigt = pflichtziele > 0
                        && erfuelltePflichtziele >= mindestensErfuellteZiele;
                break;
            case ALLE:
            default:
                erledigt = erfuelltePflichtziele == pflichtziele;
                break;
        }

        if (erledigt && status == Status.AKTIV) {
            abschliessen();
        }
        return erledigt;
    }

    private void abschliessen() {
        status = Status.ABGESCHLOSSEN;
        if (aktiveQuest == this) {
            aktiveQuest = null;
        }
    }

    // =====================================================
    // ZEITLIMIT
    // =====================================================

    /** Muss vom Spiel regelmäßig mit der verstrichenen Zeit aufgerufen werden. */
    public void zeitAktualisieren(int sekunden) {
        if (status != Status.AKTIV || sekunden <= 0) {
            return;
        }
        if (zeitlimitSekunden > 0) {
            verstricheneSekunden += sekunden;
            if (verstricheneSekunden >= zeitlimitSekunden) {
                // Bei Survival-Zielen wird das Ziel mit Ablauf der Zeit erfüllt.
                if (kategorie == Kategorie.SURVIVAL && !ziele.isEmpty()) {
                    for (QuestZiel ziel : ziele) {
                        if (!ziel.istOptional()) {
                            ziel.fortschrittErhoehen(ziel.getBenoetigt());
                        }
                    }
                    pruefen();
                } else {
                    status = Status.FEHLGESCHLAGEN;
                    if (aktiveQuest == this) {
                        aktiveQuest = null;
                    }
                }
            }
        }
    }

    // =====================================================
    // VORAUSSETZUNGEN
    // =====================================================

    public void voraussetzungHinzufuegen(Quest quest) {
        if (quest == null || quest == this) {
            throw new IllegalArgumentException("Ungültige Quest-Voraussetzung.");
        }
        voraussetzungen.add(quest);
    }

    public boolean voraussetzungenErfuellt() {
        for (Quest voraussetzung : voraussetzungen) {
            if (voraussetzung.getStatus() != Status.ABGESCHLOSSEN) {
                return false;
            }
        }
        return true;
    }

    // =====================================================
    // QUESTLOG UND ANZEIGE
    // =====================================================

    public void anzeigen() {
        System.out.println("----------------------------------");
        System.out.println(titel + " [" + status + "]");
        System.out.println(beschreibung);
        System.out.println("Kategorie: " + kategorie);
        System.out.println("Schwierigkeit: " + schwierigkeit);
        System.out.println("Zielmodus: " + zielmodus);
        for (QuestZiel ziel : ziele) {
            System.out.println("- " + ziel);
        }
        System.out.println("Belohnung: " + belohnungXP + " XP, " + belohnungGeld + " Geld");
        if (zeitlimitSekunden > 0) {
            System.out.println("Zeit: " + verstricheneSekunden + "/" + zeitlimitSekunden + " Sekunden");
        }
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
        if (aktiveQuest == null) {
            System.out.println("Keine aktive Quest.");
        } else {
            aktiveQuest.anzeigen();
        }
    }

    public static List<Quest> getQuestListe() {
        return Collections.unmodifiableList(questListe);
    }

    // =====================================================
    // EINSTELLUNGEN
    // =====================================================

    public void zielmodusSetzen(Zielmodus modus) {
        if (modus == null) {
            throw new IllegalArgumentException("Der Zielmodus darf nicht null sein.");
        }
        zielmodus = modus;
    }

    public void mindestensErfuellteZieleSetzen(int anzahl) {
        if (anzahl <= 0) {
            throw new IllegalArgumentException("Die Anzahl muss größer als 0 sein.");
        }
        mindestensErfuellteZiele = anzahl;
        zielmodus = Zielmodus.MINDESTENS;
    }

    public void schwierigkeitSetzen(Schwierigkeit schwierigkeit) {
        this.schwierigkeit = Objects.requireNonNull(schwierigkeit);
    }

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

    public void wiederholbarSetzen(boolean wiederholbar) {
        this.wiederholbar = wiederholbar;
    }

    public void zeitlimitSetzen(int sekunden) {
        if (sekunden < 0) throw new IllegalArgumentException("Zeitlimit darf nicht negativ sein.");
        zeitlimitSekunden = sekunden;
    }

    // =====================================================
    // GETTER
    // =====================================================

    public String getTitel() { return titel; }
    public String getBeschreibung() { return beschreibung; }
    public Kategorie getKategorie() { return kategorie; }
    public Status getStatus() { return status; }
    public Zielmodus getZielmodus() { return zielmodus; }
    public Schwierigkeit getSchwierigkeit() { return schwierigkeit; }
    public List<QuestZiel> getZiele() { return Collections.unmodifiableList(ziele); }
    public List<Quest> getVoraussetzungen() { return Collections.unmodifiableList(voraussetzungen); }
    public int getBelohnungXP() { return belohnungXP; }
    public int getBelohnungGeld() { return belohnungGeld; }
    public List<Object> getBelohnungsItems() { return Collections.unmodifiableList(belohnungsItems); }
    public boolean istWiederholbar() { return wiederholbar; }
    public int getZeitlimitSekunden() { return zeitlimitSekunden; }
    public int getVerstricheneSekunden() { return verstricheneSekunden; }
    public Object getZielObjekt() { return zielObjekt; }
    public String getZielTyp() { return zielTyp; }
    public boolean istAbgeschlossen() { return status == Status.ABGESCHLOSSEN; }

    /** Setzt alle Quests zurück, z. B. für einen neuen Spielstand oder Tests. */
    public static void questVerwaltungZuruecksetzen() {
        questListe.clear();
        aktiveQuest = null;
    }
}
