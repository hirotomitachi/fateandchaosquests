package pl.fcquests.data;

import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.TeamData;

/** Wspolna logika (serwer + klient): stan misji wyliczany z postepu FTB Quests. */
public final class MissionLogic {
    private MissionLogic() {
    }

    public static boolean questDone(BaseQuestFile file, TeamData data, long questId) {
        Quest q = file.getQuest(questId);
        return q != null && data.isCompleted(q);
    }

    /** Misja jest rozpoczeta, gdy ukonczony jest jej quest startowy (np. rozmowa z NPC). */
    public static boolean started(MissionDef m, BaseQuestFile file, TeamData data) {
        return questDone(file, data, m.startQuest);
    }

    /** Indeks pierwszego nieukonczonego podquesta, albo -1 gdy wszystkie ukonczone. */
    public static int currentIndex(MissionDef m, BaseQuestFile file, TeamData data) {
        for (int i = 0; i < m.subs.size(); i++) {
            if (!questDone(file, data, m.subs.get(i).ftbQuest)) {
                return i;
            }
        }
        return -1;
    }

    public static boolean complete(MissionDef m, BaseQuestFile file, TeamData data) {
        return !m.subs.isEmpty() && currentIndex(m, file, data) == -1;
    }
}
