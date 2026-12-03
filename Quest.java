import java.util.ArrayList;
import java.util.List;
public class Quest {
   // =====================================
   // ENUMS
   // =====================================
   public enum ItemQuestTyp {
       FINDEN, BENUTZEN, HERSTELLEN,
       SAMMELN, ABGEBEN, VERBESSERN
   }
   public enum MobQuestTyp {
       BESIEGEN, MEHRERE_BESIEGEN, BOSS_BESIEGEN
   }
   public enum ErkundungsQuestTyp {
       ORT_ERREICHEN, ORTE_BESUCHEN,
       GEHEIMORT_FINDEN, ORT_UNTERSUCHEN
   }
   public enum NPCQuestTyp {
       FINDEN, SPRECHEN, ESKORTIEREN,
       RETTEN, BESCHUETZEN
   }
   public enum DungeonQuestTyp {
       BETRETEN, ABSCHLIESSEN
   }
   public enum CraftingQuestTyp {
       HERSTELLEN, MEHRFACH_HERSTELLEN
   }
   public enum FortschrittQuestTyp {
       LEVEL_ERREICHEN, XP_SAMMELN,
       GELD_SAMMELN, FAehigkeit_ERLERNEN
   }
   public enum SurvivalQuestTyp {
       UEBERLEBEN, OHNE_HEILUNG, WELLEN_UEBERLEBEN
   }
   public enum StoryQuestTyp {
       EREIGNIS_AUSLOESEN, ENTSCHEIDUNG_TREFFEN,
       QUESTREIHE_ABSCHLIESSEN
   }
   // =====================================
   // QUEST-KATEGORIE
   // =====================================
   private enum Kategorie {
       NORMAL, ITEM, MOB, ERKUNDUNG,
       NPC, DUNGEON, CRAFTING,
       FORTSCHRITT, SURVIVAL, STORY
   }
   // =====================================
   // QUEST-VERWALTUNG
   // =====================================
   private static ArrayList<Quest> questListe = new ArrayList<>();
   private static Quest aktiveQuest;
   private boolean abgeschlossen = false;
   private Kategorie kategorie;
   private String beschreibung;
   // =====================================
   // QUEST-OBJEKTE
   // =====================================
   private Item gegenstand;
   private Mob gegner;
   private NPC npc;
   private Dungeon dungeon;
   private Rezept rezept;
   private Region region;
   // =====================================
   // ENUM-SPEICHER
   // =====================================
   private ItemQuestTyp itemTyp;
   private MobQuestTyp mobTyp;
   private ErkundungsQuestTyp erkundungsTyp;
   private NPCQuestTyp npcTyp;
   private DungeonQuestTyp dungeonTyp;
   private CraftingQuestTyp craftingTyp;
   private FortschrittQuestTyp fortschrittTyp;
   private SurvivalQuestTyp survivalTyp;
   private StoryQuestTyp storyTyp;
   // =====================================
   // WEITERE ATTRIBUTE
   // =====================================
   private int x;
   private int y;
   private int anzahl;
   private int wert;
   private int dauer;
   private int[][] koordinaten;
   // =====================================
   // KONSTRUKTOREN
   // =====================================
   // Normale Quest
   public Quest() {
       kategorie = Kategorie.NORMAL;
       beschreibung = "Normale Quest";
       registrieren();
   }
   // -------------------------------------
   // ITEM QUESTS
   // -------------------------------------
   public Quest(Item gegenstand, ItemQuestTyp typ) {
       this.gegenstand = gegenstand;
       this.itemTyp = typ;
       kategorie = Kategorie.ITEM;
       registrieren();
   }
   public Quest(Item gegenstand, int anzahl, ItemQuestTyp typ) {
       this.gegenstand = gegenstand;
       this.anzahl = anzahl;
       this.itemTyp = typ;
       kategorie = Kategorie.ITEM;
       registrieren();
   }
   public Quest(Item gegenstand, NPC npc, ItemQuestTyp typ) {
       this.gegenstand = gegenstand;
       this.npc = npc;
       this.itemTyp = typ;
       kategorie = Kategorie.ITEM;
       registrieren();
   }
   // -------------------------------------
   // MOB QUESTS
   // -------------------------------------
   public Quest(Mob gegner, MobQuestTyp typ) {
       this.gegner = gegner;
       this.mobTyp = typ;
       kategorie = Kategorie.MOB;
       registrieren();
   }
   public Quest(Mob gegner, int anzahl, MobQuestTyp typ) {
       this.gegner = gegner;
       this.anzahl = anzahl;
       this.mobTyp = typ;
       kategorie = Kategorie.MOB;
       registrieren();
   }
   // -------------------------------------
   // ERKUNDUNGS QUESTS
   // -------------------------------------
   // Bestimmten Ort erreichen
   public Quest(int x, int y) {
       this.x = x;
       this.y = y;
       erkundungsTyp = ErkundungsQuestTyp.ORT_ERREICHEN;
       kategorie = Kategorie.ERKUNDUNG;
       registrieren();
   }
   public Quest(int x, int y, ErkundungsQuestTyp typ) {
       this.x = x;
       this.y = y;
       this.erkundungsTyp = typ;
       kategorie = Kategorie.ERKUNDUNG;
       registrieren();
   }
   // Mehrere Orte besuchen
   public Quest(int[][] koordinaten, ErkundungsQuestTyp typ) {
       this.koordinaten = koordinaten;
       this.erkundungsTyp = typ;
       kategorie = Kategorie.ERKUNDUNG;
       registrieren();
   }
   // -------------------------------------
   // NPC QUESTS
   // -------------------------------------
   public Quest(NPC npc, NPCQuestTyp typ) {
       this.npc = npc;
       this.npcTyp = typ;
       kategorie = Kategorie.NPC;
       registrieren();
   }
   public Quest(NPC npc, int x, int y, NPCQuestTyp typ) {
       this.npc = npc;
       this.x = x;
       this.y = y;
       this.npcTyp = typ;
       kategorie = Kategorie.NPC;
       registrieren();
   }
   // -------------------------------------
   // DUNGEON QUESTS
   // -------------------------------------
   public Quest(Dungeon dungeon, DungeonQuestTyp typ) {
       this.dungeon = dungeon;
       this.dungeonTyp = typ;
       kategorie = Kategorie.DUNGEON;
       registrieren();
   }
   // -------------------------------------
   // CRAFTING QUESTS
   // -------------------------------------
   public Quest(Rezept rezept, int anzahl, CraftingQuestTyp typ) {
       this.rezept = rezept;
       this.anzahl = anzahl;
       this.craftingTyp = typ;
       kategorie = Kategorie.CRAFTING;
       registrieren();
   }
   // -------------------------------------
   // FORTSCHRITTS QUESTS
   // -------------------------------------
   public Quest(int wert, FortschrittQuestTyp typ) {
       this.wert = wert;
       this.fortschrittTyp = typ;
       kategorie = Kategorie.FORTSCHRITT;
       registrieren();
   }
   // -------------------------------------
   // SURVIVAL QUESTS
   // -------------------------------------
   public Quest(Region region, int dauer, SurvivalQuestTyp typ) {
       this.region = region;
       this.dauer = dauer;
       this.survivalTyp = typ;
       kategorie = Kategorie.SURVIVAL;
       registrieren();
   }
   // -------------------------------------
   // STORY QUESTS
   // -------------------------------------
   public Quest(String beschreibung, StoryQuestTyp typ) {
       this.beschreibung = beschreibung;
       this.storyTyp = typ;
       kategorie = Kategorie.STORY;
       registrieren();
   }
   // =====================================
   // QUEST REGISTRIEREN
   // =====================================
   private void registrieren() {
       questListe.add(this);
       // Erste Quest wird automatisch aktiv
       if (aktiveQuest == null) {
           aktiveQuest = this;
       }
   }
   // =====================================
   // QUEST ANZEIGEN
   // =====================================
   public void anzeigen() {
       System.out.println("-------------------------");
       if (this == aktiveQuest) {
           System.out.println("[AKTIVE QUEST]");
       }
       if (abgeschlossen) {
           System.out.println("[ABGESCHLOSSEN]");
       }
       switch (kategorie) {
           case NORMAL:
               System.out.println("Normale Quest");
               break;
           case ITEM:
               System.out.println("Item: " + gegenstand);
               System.out.println("Typ: " + itemTyp);
               break;
           case MOB:
               System.out.println("Gegner: " + gegner);
               System.out.println("Typ: " + mobTyp);
               if (anzahl > 0) {
                   System.out.println("Anzahl: " + anzahl);
               }
               break;
           case ERKUNDUNG:
               System.out.println("Erkundungsquest: " + erkundungsTyp);
               System.out.println("Ziel: X=" + x + " Y=" + y);
               break;
           case NPC:
               System.out.println("NPC: " + npc);
               System.out.println("Typ: " + npcTyp);
               break;
           case DUNGEON:
               System.out.println("Dungeon: " + dungeon);
               System.out.println("Typ: " + dungeonTyp);
               break;
           case CRAFTING:
               System.out.println("Rezept: " + rezept);
               System.out.println("Anzahl: " + anzahl);
               break;
           case FORTSCHRITT:
               System.out.println("Fortschritt: " + fortschrittTyp);
               System.out.println("Zielwert: " + wert);
               break;
           case SURVIVAL:
               System.out.println("Überlebe: " + dauer);
               System.out.println("Typ: " + survivalTyp);
               break;
           case STORY:
               System.out.println(beschreibung);
               System.out.println("Typ: " + storyTyp);
               break;
       }
       System.out.println("-------------------------");
   }
   // =====================================
   // KOMPLETTES QUESTLOG ANZEIGEN
   // =====================================
   public static void questLogAnzeigen() {
       System.out.println("========== QUESTLOG ==========");
       for (int i = 0; i < questListe.size(); i++) {
           System.out.println("Quest Nummer: " + (i + 1));
           questListe.get(i).anzeigen();
       }
       System.out.println("========== ENDE ==========");
   }
   // =====================================
   // AKTIVE QUEST ANZEIGEN
   // =====================================
   public static void aktiveQuestAnzeigen() {
       if (aktiveQuest != null) {
           System.out.println("========== AKTIVE QUEST ==========");
           aktiveQuest.anzeigen();
       }
   }
   // =====================================
   // AKTIVE QUEST WECHSELN
   // =====================================
   public static void questWechseln(int nummer, Spieler spieler) {
       if (nummer < 0 || nummer >= questListe.size()) {
           System.out.println("Diese Quest existiert nicht!");
           return;
       }
       aktiveQuest = questListe.get(nummer);
       System.out.println("Neue aktive Quest:");
       aktiveQuest.anzeigen();
       // Direkt nach dem Aktivieren überprüfen
       pruefenAktiveQuest(spieler);
   }
   // =====================================
   // QUEST FORTSCHRITT PRÜFEN
   // =====================================
   public static void pruefenAktiveQuest(Spieler spieler) {
       if (aktiveQuest == null) {
           return;
       }
       aktiveQuest.pruefen(spieler);
   }
   // =====================================
   // EINZELNE QUEST PRÜFEN
   // =====================================
   private void pruefen(Spieler spieler) {
       if (abgeschlossen) {
           return;
       }
       boolean erledigt = false;
       switch (kategorie) {
           case ITEM:
               switch (itemTyp) {
                   case FINDEN:
                       erledigt = spieler.hatItem(gegenstand);
                       break;
                   case BENUTZEN:
                       erledigt = spieler.hatBenutzt(gegenstand);
                       break;
                   case HERSTELLEN:
                       erledigt = spieler.hatHergestellt(gegenstand);
                       break;
                   case SAMMELN:
                       erledigt = spieler.anzahlItem(gegenstand) >= anzahl;
                       break;
                   case ABGEBEN:
                       erledigt = spieler.hatAbgegeben(gegenstand, npc);
                       break;
                   case VERBESSERN:
                       erledigt = spieler.hatVerbessert(gegenstand);
                       break;
               }
               break;
           case MOB:
               switch (mobTyp) {
                   case BESIEGEN:
                   case BOSS_BESIEGEN:
                       erledigt = gegner.istBesiegt();
                       break;
                   case MEHRERE_BESIEGEN:
                       erledigt = spieler.anzahlBesiegteMobs(gegner) >= anzahl;
                       break;
               }
               break;
           case ERKUNDUNG:
               switch (erkundungsTyp) {
                   case ORT_ERREICHEN:
                   case GEHEIMORT_FINDEN:
                       erledigt =
                           spieler.getX() == x &&
                           spieler.getY() == y;
                       break;
                   case ORTE_BESUCHEN:
                       erledigt = spieler.hatAlleKoordinatenBesucht(koordinaten);
                       break;
                   case ORT_UNTERSUCHEN:
                       erledigt = spieler.hatOrtUntersucht(x, y);
                       break;
               }
               break;
           case NPC:
               switch (npcTyp) {
                   case FINDEN:
                       erledigt = spieler.hatNPCGefunden(npc);
                       break;
                   case SPRECHEN:
                       erledigt = spieler.hatMitNPCGesprochen(npc);
                       break;
                   case ESKORTIEREN:
                       erledigt = spieler.npcIstAmZiel(npc, x, y);
                       break;
                   case RETTEN:
                       erledigt = spieler.hatNPCGerettet(npc);
                       break;
                   case BESCHUETZEN:
                       erledigt = spieler.hatNPCBeschuetzt(npc);
                       break;
               }
               break;
           case DUNGEON:
               switch (dungeonTyp) {
                   case BETRETEN:
                       erledigt = spieler.hatDungeonBetreten(dungeon);
                       break;
                   case ABSCHLIESSEN:
                       erledigt = spieler.hatDungeonAbgeschlossen(dungeon);
                       break;
               }
               break;
           case CRAFTING:
               switch (craftingTyp) {
                   case HERSTELLEN:
                   case MEHRFACH_HERSTELLEN:
                       erledigt =
                           spieler.anzahlHergestellteRezepte(rezept) >= anzahl;
                       break;
               }
               break;
           case FORTSCHRITT:
               switch (fortschrittTyp) {
                   case LEVEL_ERREICHEN:
                       erledigt = spieler.getLevel() >= wert;
                       break;
                   case XP_SAMMELN:
                       erledigt = spieler.getGesammelteXP() >= wert;
                       break;
                   case GELD_SAMMELN:
                       erledigt = spieler.getGeld() >= wert;
                       break;
                   case FAehigkeit_ERLERNEN:
                       erledigt = spieler.anzahlFaehigkeiten() >= wert;
                       break;
               }
               break;
           case SURVIVAL:
               switch (survivalTyp) {
                   case UEBERLEBEN:
                       erledigt = spieler.hatZeitUeberlebt(dauer);
                       break;
                   case OHNE_HEILUNG:
                       erledigt = spieler.hatOhneHeilungUeberlebt(dauer);
                       break;
                   case WELLEN_UEBERLEBEN:
                       erledigt = spieler.hatWellenUeberlebt(wert);
                       break;
               }
               break;
           case STORY:
               switch (storyTyp) {
                   case EREIGNIS_AUSLOESEN:
                       erledigt = spieler.hatEreignisAusgeloest(beschreibung);
                       break;
                   case ENTSCHEIDUNG_TREFFEN:
                       erledigt = spieler.hatEntscheidungGetroffen(beschreibung);
                       break;
                   case QUESTREIHE_ABSCHLIESSEN:
                       erledigt = spieler.hatQuestreiheAbgeschlossen(beschreibung);
                       break;
               }
               break;
       }
       if (erledigt) {
           abgeschlossen = true;
           System.out.println("Quest abgeschlossen: " + beschreibung);
       }
   }
   // =====================================
   // GETTER
   // =====================================
   public static Quest getAktiveQuest() {
       return aktiveQuest;
   }
   public static List<Quest> getQuestListe() {
       return java.util.Collections.unmodifiableList(questListe);
   }
   public boolean istAbgeschlossen() {
       return abgeschlossen;
   }
}