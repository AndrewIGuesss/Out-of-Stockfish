import java.util.Arrays;

public class TTEntry
{
    public static final byte EXACT = 1;
    public static final byte LOWER = 2;
    public static final byte UPPER = 3;
    public static final int TT_SIZE = 1 << 20;

    public static long[] keys = new long[TT_SIZE];
    public static int[] depths = new int[TT_SIZE];
    public static int[] scores = new int[TT_SIZE];
    public static byte[] flags = new byte[TT_SIZE];
    public static int[] moves = new int[TT_SIZE];

    public static void clear()
    {
        Arrays.fill(flags, (byte) 0);
    }
}
