public final class OfflineLevelCheatCheck {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        int checks = 0;
        for (int exp = 0; exp <= Progression.experienceForLevel(70); exp++) {
            int next = OfflineLevelCheat.nextExperience(exp);
            check(Progression.level(next) == Math.min(70, Progression.level(exp) + 1));
            check(next >= exp); checks += 2;
        }
        check(OfflineLevelCheat.nextExperience(Integer.MAX_VALUE) == Integer.MAX_VALUE);
        int exp = 0;
        for (int i = 0; i < 24; i++) exp = OfflineLevelCheat.nextExperience(exp);
        check(Progression.level(exp) == 25);
        byte[] data = OfflineLevelCheat.updatedRecord(null, exp, 12);
        check(data.length == 12 && ExperienceRecord.get(data, 0) == exp && ExperienceRecord.get(data, 4) == 12);
        check(ExperienceRecord.get(data, 8) == ExperienceRecord.CURVE);
        byte[] receipt = new byte[20]; System.arraycopy(data,0,receipt,0,12);
        ExperienceRecord.put(receipt, 12, ExperienceRecord.RECEIPT);
        ExperienceRecord.put(receipt, 16, 987);
        byte[] updated = OfflineLevelCheat.updatedRecord(receipt, OfflineLevelCheat.nextExperience(exp), 12);
        check(updated.length == 20 && ExperienceRecord.get(updated, 12) == ExperienceRecord.RECEIPT && ExperienceRecord.get(updated, 16) == 987);
        check(ExperienceRecord.get(receipt, 0) == exp && Progression.level(ExperienceRecord.get(updated, 0)) == 26);
        byte[] legacy = new byte[16]; ExperienceRecord.put(legacy, 4, 12);
        ExperienceRecord.put(legacy, 8, ExperienceRecord.RECEIPT); ExperienceRecord.put(legacy, 12, 345);
        byte[] migrated = OfflineLevelCheat.updatedRecord(legacy, exp, 12);
        check(migrated.length == 20 && ExperienceRecord.get(migrated, 16) == 345);
        System.out.println("PASS: " + (checks + 7) + " checks; XP curve, LV25 unlock, LV70 cap, record and receipt preservation.");
    }
}
