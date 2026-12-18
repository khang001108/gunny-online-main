/** Local-only character level test. Preserve existing XP record and payout receipt. */
final class OfflineLevelCheat {
    private OfflineLevelCheat() {}
    static int nextExperience(int exp) {
        int level = Progression.level(exp);
        return level >= 70 ? exp : Progression.experienceForLevel(level + 1);
    }
    static byte[] updatedRecord(byte[] previous, int exp, int wins) {
        byte[] data;
        if (previous == null) data = new byte[12];
        else {
            byte[] migrated = ExperienceRecord.migrate(previous);
            data = new byte[migrated.length];
            System.arraycopy(migrated, 0, data, 0, data.length);
        }
        ExperienceRecord.put(data, 0, exp);
        ExperienceRecord.put(data, 4, wins);
        ExperienceRecord.put(data, 8, ExperienceRecord.CURVE);
        return data;
    }
}
