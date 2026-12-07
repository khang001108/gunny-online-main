/** One-degree aim pulses; independent of the keypad repeat rate and render FPS. */
final class AimKeyRepeat {
    static final int FIRST_REPEAT_MS = 300, REPEAT_MS = 80;
    private final int[] taps = new int[16];
    private int head, size, repeat;
    private long next;
    void reset() { head = size = repeat = 0; next = 0; }
    void press(int dir, long now) {
        if (dir != 4 && dir != 8) return;
        if (size < taps.length) { taps[(head + size) % taps.length] = dir; size++; }
        repeat = dir; next = now + FIRST_REPEAT_MS;
    }
    void release(int dir) { if (repeat == dir) repeat = 0; }
    int peek(int held, long now) {
        if (size > 0) return taps[head];
        if ((held & repeat) == 0) { repeat = 0; return 0; }
        if (now < next - FIRST_REPEAT_MS) { next = now + FIRST_REPEAT_MS; return 0; }
        return now >= next ? repeat : 0;
    }
    void consume(int pulse, long now) {
        if (pulse == 0) return;
        if (size > 0) { head = (head + 1) % taps.length; size--; }
        else next = now + REPEAT_MS;
    }
}
