import java.util.Arrays;

public class Eval 
{
    public static int[] params = new int[Param.TOTAL_SIZE];

    public static int phase = 0;

    // THIS WONT WORK WITH SMP
    // bit index read from right to left: 7 6 5 4 3 2 1 0
    private static int[] pawnPrecompBlack = new int[10];
    private static int[] pawnPrecompWhite = new int[10];
    // rows attacked by each color's pawns, per file (same padding / bit layout as above)
    private static int[] pawnAttackPrecompBlack = new int[10];
    private static int[] pawnAttackPrecompWhite = new int[10];
    // king zone for each king: [0] min row, [1] max row, [2] min col, [3] max col
    public static int whiteKingZone[] = new int[4];
    public static int blackKingZone[] = new int[4];

    // piece precomp
    //public static long piecePrecomp;

    // eval breakdown
    // evalBreakDown    [eval term index (.ordinal)]    [0 - white / 1 - black]    [0 - mid game / 1 - end game]
    public static int[][][] evalBreakDown = new int[EvalTerm.SIZE][2][2];
    private static boolean recordBreakDown = false;

    // threat non pawn count
    // index 0 - hits rook / index 1 - hits queen / index 2 - hits king
    public static int[] threats = {0, 0, 0};
    // king attack counts, white = white pieces attacking the black king, black = black pieces attacking the white king
    public static int whiteAttackers = 0;
    public static int whiteAttackUnits = 0;
    public static int blackAttackers = 0;
    public static int blackAttackUnits = 0;
    public static boolean whiteHasQueen = false;
    public static boolean blackHasQueen = false;

    //indiv piece bonuses
    // piece square tables from whites view (row 0 is rank 8), black uses row 7 - row

    private static final int[][] PAWN_TABLE = {
        //a    b    c    d    e    f    g    h
        {785, 790, 795, 800, 800, 795, 790, 785}, // 8
        { 97, 118,  86, 111, 105, 119,  30,  10}, // 7
        { -1,   8,  35,  33,  68,  87,  33,  -9}, // 6
        {-14,  12,   9,  26,  26,  17,  10, -24}, // 5
        {-27, -16,   0,  13,  15,   3,  -9, -33}, // 4
        {-22, -13,  -2,  -8,   2,  -2,  15, -18}, // 3
        {-29,  -7, -23, -22, -17,  11,  19, -26}, // 2
        {  0,   0,   0,   0,   0,   0,   0,   0}  // 1
    };

    private static final int[][] PAWN_ENDGAME_TABLE = {
        //a    b    c    d    e    f    g    h
        {800, 800, 800, 800, 800, 800, 800, 800}, // 8
        {122, 117, 100,  81,  92,  75, 119, 149}, // 7
        { 55,  47,  25,   6, -10,  -3,  26,  39}, // 6
        { 36,  16,   6, -12,  -9,  -1,  10,  19}, // 5
        { 25,  16,   2,  -7,  -4,  -2,   3,   8}, // 4
        { 11,   8,  -1,   2,   4,   4,  -7,  -2}, // 3
        { 20,   7,  16,   7,  14,   7,  -2,  -3}, // 2
        {  0,   0,   0,   0,   0,   0,   0,   0}  // 1
    };

        private static final int[][] KNIGHT_TABLE = {
        //a    b    c    d    e    f    g    h
        {-91, -32,   1, -12,   7, -31, -38, -92}, // 8
        {-23,   3,  28,  30,  20,  21,   3, -18}, // 7
        {-11,  27,  39,  47,  46,  49,  37,   3}, // 6
        {  8,  34,  42,  59,  49,  54,  36,  22}, // 5
        {  7,  21,  38,  40,  45,  39,  34,  10}, // 4
        { -5,  15,  28,  36,  38,  36,  29,   1}, // 3
        { -8,  -7,  12,  24,  26,  25,   5,  -2}, // 2
        {-31,  -1,  -9,   3,   9,   5,   1, -30}  // 1
    };

    private static final int[][] BISHOP_TABLE = {
        //a    b    c    d    e    f    g    h
        {-29, -18, -26, -18, -10, -16,  -9, -24}, // 8
        {-16,  -5,  -9, -18,   0,   4,  -3, -38}, // 7
        {-10,   0,   2,   2,  -1,   7,   7,  -1}, // 6
        { -6,  -8,   6,  14,  12,   8,  -7,  -3}, // 5
        { -7,   3,   3,  16,  12,   0,  -2,  -3}, // 4
        { -6,   6,  12,   8,  12,  13,   6,  -3}, // 3
        { -3,  12,   6,   2,   8,   7,  26, -11}, // 2
        {-20,   2,  -5,  -2,   0,  -5,  -8, -15}  // 1
    };

    private static final int[][] ROOK_TABLE = {
        //a    b    c    d    e    f    g    h
        { 16,  15,  16,  18,  19,  16,  15,  15}, // 8
        {  7,   8,  10,  10,   5,  14,  10,  11}, // 7
        {  7,  11,   8,   9,   5,  10,  12,   5}, // 6
        {  3,   2,  11,   6,   6,  14,   2,   5}, // 5
        { -3,   4,   6,   3,   3,   2,   5,  -6}, // 4
        { -7,   0,  -1,   0,   1,   2,   2, -10}, // 3
        {-11,   1,   0,   5,   3,   7,  -1, -23}, // 2
        {  0,   4,   8,   8,   8,  11,  -6,  -3}  // 1
    };

    private static final int[][] QUEEN_TABLE = {
        //a    b    c    d    e    f    g    h
        {-13,  16,  21,  20,  43,  37,  31,  41}, // 8
        {-13, -23,   8,  24,  21,  42,  34,  44}, // 7
        { -4,  -7,  -1,  17,  34,  47,  42,  53}, // 6
        { -4,  -9,  -3,  -2,  15,  22,  28,  20}, // 5
        {  6,  -4,   1,   4,   8,  13,  22,  20}, // 4
        {  4,   5,   5,   6,   7,  13,  22,  23}, // 3
        {-10,   1,  14,  13,  20,  17,  -1,   9}, // 2
        {  6,  -3,   4,  16,   6,  -5,  -4, -27}  // 1
    };

    private static final int[][] KING_MIDDLEGAME_TABLE = {
        //a    b    c    d    e    f    g    h
        {-67,  13,  20,  -3, -59, -22,   8, -28}, // 8
        { 19,   7,   0,   4, -11,   5,  -6, -45}, // 7
        {  4,  26,  27,  -2,  -5,  26,  30, -19}, // 6
        {  2,   8,  15, -13, -15,  -5,   5, -38}, // 5
        {-29,  34,   0, -39, -32, -24, -15, -38}, // 4
        { 10,  18,  12, -20, -18,  -8,  20,  -7}, // 3
        { 37,  49,  22, -23, -10,  13,  49,  52}, // 2
        { 18,  79,  33, -16,  13,   7,  40,  58}  // 1
    };

    private static final int[][] KING_ENDGAME_TABLE = {
        //a    b    c    d    e    f    g    h
        {-75, -32,  -4, -19,   4,  29,  11,   0}, // 8
        {-15,  17,  15,  21,  23,  38,  25,  24}, // 7
        {  1,  12,  13,  18,  18,  43,  42,  16}, // 6
        {-14,  17,  19,  26,  25,  29,  27,   8}, // 5
        {-12,  -8,  21,  29,  28,  25,  11,  -4}, // 4
        {-15,  -1,  13,  24,  27,  19,   7,  -4}, // 3
        {-32, -11,  10,  21,  19,  10,  -6, -24}, // 2
        {-60, -44, -22,   7,  -9,  -2, -37, -56}  // 1
    };

    // fill params with the current values, same numbers as the tables and constants above
    // has to stay below the tables, static blocks run in file order
    static 
    {
        int[] material = {91, 306, 328, 537, 981};
        for (int i = 0; i < material.length; i++) params[Param.MATERIAL.offset() + i] = material[i];

        // piece square tables
        copyTable(PAWN_TABLE, Param.PAWN_PST_MG);
        copyTable(PAWN_ENDGAME_TABLE, Param.PAWN_PST_EG);
        copyTable(KNIGHT_TABLE, Param.KNIGHT_PST);
        copyTable(BISHOP_TABLE, Param.BISHOP_PST);
        copyTable(ROOK_TABLE, Param.ROOK_PST);
        copyTable(QUEEN_TABLE, Param.QUEEN_PST);
        copyTable(KING_MIDDLEGAME_TABLE, Param.KING_PST_MG);
        copyTable(KING_ENDGAME_TABLE, Param.KING_PST_EG);

        // pawn structure
        int[] passedPawn = {0, 6, 8, 25, 61, 138, 143, 0};
        int[] passedPawnKingDist = {0, 0, 1, 8, 17, 27, 29, 0};
        for (int i = 0; i < passedPawn.length; i++) params[Param.PASSED_PAWN.offset() + i] = passedPawn[i];
        for (int i = 0; i < passedPawnKingDist.length; i++) params[Param.PASSED_PAWN_KING_DIST.offset() + i] = passedPawnKingDist[i];
        params[Param.DOUBLED_PAWN.offset()] = 10;
        params[Param.ISOLATED_PAWN.offset()] = 11;

        // mobility
        params[Param.KNIGHT_MOBILITY.offset()] = 2;
        params[Param.BISHOP_MOBILITY.offset()] = 4;
        params[Param.ROOK_MOBILITY_MG.offset()] = 2;
        params[Param.ROOK_MOBILITY_EG.offset()] = 3;
        params[Param.QUEEN_MOBILITY_MG.offset()] = 1;
        params[Param.QUEEN_MOBILITY_EG.offset()] = 10;

        // piece lines, order: own piece, enemy king, enemy queen, last slot
        int[] bishopLines = {5, 51, 36, 7};
        int[] rookFiles = {16, 25, 29, 9};
        for (int i = 0; i < 4; i++)
        {
            params[Param.BISHOP_LINES.offset() + i] = bishopLines[i];
            params[Param.ROOK_FILES.offset() + i] = rookFiles[i];
        }

        // rook open files, order: open, semi-open
        params[Param.ROOK_OPEN_FILE.offset()] = 13;
        params[Param.ROOK_OPEN_FILE.offset() + 1] = 11;

        // rook on seventh
        params[Param.ROOK_7TH_PAWN.offset()] = -13;
        params[Param.ROOK_7TH_PAWN.offset() + 1] = 11;
        params[Param.ROOK_7TH_KING.offset()] = 16;
        params[Param.ROOK_7TH_KING.offset() + 1] = 16;

        // misc
        params[Param.EARLY_QUEEN.offset()] = -11;
        params[Param.BISHOP_PAIR.offset()] = 41;

        // king safety
        params[Param.KING_SHIELD.offset()] = 3;            // edge file 
        params[Param.KING_SHIELD.offset() + 1] = 8;        // shield pawn
        params[Param.KING_OPEN_FILE.offset()] = -13;       // half open
        params[Param.KING_OPEN_FILE.offset() + 1] = -40;   // open

        // king attack, weight per attacking piece: N, B, R, Q
        int[] kingAttackWeight = {2, 1, 3, 2};
        for (int i = 0; i < kingAttackWeight.length; i++) params[Param.KING_ATTACK_WEIGHT.offset() + i] = kingAttackWeight[i];

        // king danger by total attack units (index = min(units, 9)), only used with 2+ attackers
        int[] kingDanger = {0, 0, 12, 12, 25, 41, 75, 108, 140, 181}; // tuned, 3 and 8 smoothed so it never goes down
        for (int i = 0; i < kingDanger.length; i++) params[Param.KING_DANGER.offset() + i] = kingDanger[i];

        params[Param.CASTLING_RIGHTS.offset()] = -35;

        // threats
        int[] pawnThreat = {28, 38, 21, 35};    // N B R Q
        int[] minorThreat = {20, 11};           // R Q
        int rookThreat = 17;                    // Q

        params[Param.THREAT_BY_ROOK.offset()] = rookThreat;
        for (int i = 0; i < pawnThreat.length; i++)
        {
            params[Param.THREAT_BY_PAWN.offset() + i] = pawnThreat[i];
            if (i < 2) params[Param.THREAT_BY_MINOR.offset() + i] = minorThreat[i];
        }

        params[Param.MOP_UP.offset()] = 10;     // center distance
        params[Param.MOP_UP.offset() + 1] = 4;  // king distance
    }

    private static void copyTable(int[][] table, Param param)
    {
        for (int row = 0; row < 8; row++)
        {
            for (int col = 0; col < 8; col++)
            {
                params[param.offset() + row * 8 + col] = table[row][col];
            }
        }
    }

    private static int fileIndex(int col) {return  col + 1;}

    private static int term(int value, boolean isWhite, int termIndex, GamePhase phase)
    {
        if (recordBreakDown)
        {
            if (phase == GamePhase.BOTH)
            {
                evalBreakDown[termIndex][isWhite? 0 : 1][0] += value;
                evalBreakDown[termIndex][isWhite? 0 : 1][1] += value;
            }
            else if (phase == GamePhase.MID) evalBreakDown[termIndex][isWhite? 0 : 1][0] += value;
            else evalBreakDown[termIndex][isWhite? 0 : 1][1] += value;
        }
        return value;
    }

    public static int evalBoard (Board board, boolean breakDown)
    {
        Arrays.fill(pawnPrecompBlack, 0);
        Arrays.fill(pawnPrecompWhite, 0);
        Arrays.fill(pawnAttackPrecompBlack, 0);
        Arrays.fill(pawnAttackPrecompWhite, 0);
        //piecePrecomp = 0;

        for (int row = 0; row < 8; row++)
        {
            for (int col = 0; col < 8; col++) 
            {
                Piece scanPiece = board.getPiece(row, col);

                /*if (scanPiece.isOccupied())
                {
                    piecePrecomp |= 1L << Moves.coords(row, col);
                } */
                if (scanPiece == Piece.W_PAWN)
                {
                    pawnPrecompWhite[fileIndex(col)] |= (1 << row);
                    pawnAttackPrecompWhite[fileIndex(col) + 1] |= (1 << (row - 1));
                    pawnAttackPrecompWhite[fileIndex(col) - 1] |= (1 << (row - 1));
                }
                else if (scanPiece == Piece.B_PAWN) 
                {
                    pawnPrecompBlack[fileIndex(col)] |= (1 << row);
                    pawnAttackPrecompBlack[fileIndex(col) + 1] |= (1 << (row + 1));
                    pawnAttackPrecompBlack[fileIndex(col) - 1] |= (1 << (row + 1));
                }
            }
        }

        int midGameScore = 0;
        int endGameScore = 0;

        int whiteMaterialValue = 0; 
        int blackMaterialValue = 0;

        int whitePawnCount = 0;
        int blackPawnCount = 0;
        int whiteBishopCount = 0;
        int blackBishopCount = 0;

        int[] whiteKingLoc = board.getWhiteKingLoc();
        int[] blackKingLoc = board.getBlackKingLoc();

        whiteKingZone[0] = Math.max(whiteKingLoc[0] - 2, 0);
        whiteKingZone[1] = Math.min(whiteKingLoc[0] + 1, 7);
        whiteKingZone[2] = Math.max(whiteKingLoc[1] - 1, 0);
        whiteKingZone[3] = Math.min(whiteKingLoc[1] + 1, 7);

        blackKingZone[0] = Math.max(blackKingLoc[0] - 1, 0);
        blackKingZone[1] = Math.min(blackKingLoc[0] + 2, 7);
        blackKingZone[2] = Math.max(blackKingLoc[1] - 1, 0);
        blackKingZone[3] = Math.min(blackKingLoc[1] + 1, 7);

        int whiteMinorPiecesHome = 0;
        int blackMinorPiecesHome = 0;
        boolean whiteQueenMoved = false;
        boolean blackQueenMoved = false;

        phase = 0;
        whiteAttackers = 0;
        whiteAttackUnits = 0;
        blackAttackers = 0;
        blackAttackUnits = 0;
        whiteHasQueen = false;
        blackHasQueen = false;

        recordBreakDown = breakDown;
        if (recordBreakDown) evalBreakDown = new int[EvalTerm.SIZE][2][2];

        for (int row = 0; row < 8; row++)
        {
            for (int col = 0; col < 8; col++)
            {
                Piece currentPiece = board.getPiece(row, col);
                if (currentPiece.isOccupied())
                {
                    boolean isWhite = currentPiece.isWhite();
                    int sideMulti = isWhite? 1 : -1;

                    // skip king
                    if (currentPiece.getPiece() == 'K') continue;

                    int centipawns = term(params[Param.MATERIAL.offset() + currentPiece.ordinal() % 6], isWhite, EvalTerm.MATERIAL.ordinal(), GamePhase.BOTH);

                    if (isWhite) whiteMaterialValue += currentPiece.value();
                    else blackMaterialValue += currentPiece.value();
                    
                    int tableRow = isWhite? row : 7 - row;

                    if (currentPiece.getPiece() == 'P')
                    {
                        midGameScore += term(params[Param.PAWN_PST_MG.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.MID) * sideMulti;
                        endGameScore += term(params[Param.PAWN_PST_EG.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.END) * sideMulti;
                        if (isWhite) whitePawnCount++;
                        else blackPawnCount++;

                        int passedPawnBonus = 0;
                        int doubledPawnPenalty = 0;
                        int isolatedPawnPenalty = 0;

                        
                        if (isWhite)
                        {
                            int whiteAheadMask = (1 << row) - 1;

                            // doubled
                            int whiteBitDoubledPawns = whiteAheadMask & pawnPrecompWhite[fileIndex(col)];
                            doubledPawnPenalty = Integer.bitCount(whiteBitDoubledPawns) * params[Param.DOUBLED_PAWN.offset()];

                            // isolated
                            if ((pawnPrecompWhite[fileIndex(col) + 1] | pawnPrecompWhite[fileIndex(col) - 1]) == 0) isolatedPawnPenalty = params[Param.ISOLATED_PAWN.offset()];
                        
                            // passed
                            if (((pawnPrecompBlack[fileIndex(col) - 1] | pawnPrecompBlack[fileIndex(col)] | pawnPrecompBlack[fileIndex(col) + 1]) & whiteAheadMask) == 0)
                            {
                                int kingDist = Math.max(Math.abs(whiteKingLoc[0] - row), Math.abs(whiteKingLoc[1] - col));
                                int enmyKingDist = Math.max(Math.abs(blackKingLoc[0] - row), Math.abs(blackKingLoc[1] - col));
                                passedPawnBonus = params[Param.PASSED_PAWN.offset() + 7 - row] + (params[Param.PASSED_PAWN_KING_DIST.offset() + 7 - row] * (enmyKingDist - kingDist)); 
                            }
                        }
                        else
                        {
                            int blackAheadMask = ~((1 << row + 1) - 1) & 0xFF;
                            
                            // doubled
                            int blackBitDoubledPawns = blackAheadMask & pawnPrecompBlack[fileIndex(col)];
                            doubledPawnPenalty = Integer.bitCount(blackBitDoubledPawns) * params[Param.DOUBLED_PAWN.offset()];

                            // isolated
                            if ((pawnPrecompBlack[fileIndex(col) + 1] | pawnPrecompBlack[fileIndex(col) - 1]) == 0) isolatedPawnPenalty = params[Param.ISOLATED_PAWN.offset()];
                        
                            // passed
                            if (((pawnPrecompWhite[fileIndex(col) - 1] | pawnPrecompWhite[fileIndex(col)] | pawnPrecompWhite[fileIndex(col) + 1]) & blackAheadMask) == 0)
                            {
                                int kingDist = Math.max(Math.abs(blackKingLoc[0] - row), Math.abs(blackKingLoc[1] - col));
                                int enmyKingDist = Math.max(Math.abs(whiteKingLoc[0] - row), Math.abs(whiteKingLoc[1] - col));
                                passedPawnBonus = params[Param.PASSED_PAWN.offset() + row] + (params[Param.PASSED_PAWN_KING_DIST.offset() + row] * (enmyKingDist - kingDist)); 
                            }
                        }

                        endGameScore += term(passedPawnBonus, isWhite, EvalTerm.PASSED_PAWNS.ordinal(), GamePhase.END) * sideMulti;
                        centipawns += term(-doubledPawnPenalty, isWhite, EvalTerm.DOUBLED_PAWNS.ordinal(), GamePhase.BOTH);
                        centipawns += term(-isolatedPawnPenalty, isWhite, EvalTerm.ISOLATED_PAWNS.ordinal(), GamePhase.BOTH);
                    }
                    else if (currentPiece.getPiece() == 'N')
                    {
                        centipawns += term(params[Param.KNIGHT_PST.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.BOTH);

                        int mobility = Moves.mobilityCount(board, row, col, Moves.KNIGHT_R, Moves.KNIGHT_C, Piece.EMPTY, false, threats) * params[Param.KNIGHT_MOBILITY.offset()];
                        centipawns += term(mobility, isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.BOTH);
                        
                        if (threats[2] != 0) 
                        {
                            if (isWhite) { whiteAttackers++; whiteAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset()]; }
                            else { blackAttackers++; blackAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset()]; }
                        }

                        int threatened = 0;
                        int[] enemyPawnAttack = isWhite? pawnAttackPrecompBlack : pawnAttackPrecompWhite;
                        if ((enemyPawnAttack[fileIndex(col)] & (1 << row)) != 0) threatened -= params[Param.THREAT_BY_PAWN.offset()];
                        threatened += threats[0] * params[Param.THREAT_BY_MINOR.offset()];
                        threatened += threats[1] * params[Param.THREAT_BY_MINOR.offset() + 1];
                        centipawns += term(threatened, isWhite, EvalTerm.PIECE_THREATS.ordinal(), GamePhase.BOTH);

                        phase += 1;

                             if (((row == 7 && col == 1) || (row == 7 && col == 6)) && isWhite) whiteMinorPiecesHome++;
                        else if (((row == 0 && col == 1) || (row == 0 && col == 6)) && !isWhite) blackMinorPiecesHome++;
                    }
                    else if (currentPiece.getPiece() == 'B') 
                    {
                        centipawns += term(params[Param.BISHOP_PST.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.BOTH);
                        
                        int mobility = Moves.mobilityCount(board, row, col, Moves.DIAG_R, Moves.DIAG_C, Piece.EMPTY, true, threats) * params[Param.BISHOP_MOBILITY.offset()];
                        centipawns += term(mobility, isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.BOTH);
                        
                        if (threats[2] != 0) 
                        {
                            if (isWhite) { whiteAttackers++; whiteAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 1]; }
                            else { blackAttackers++; blackAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 1]; }
                        }

                        int threatened = 0;
                        int[] enemyPawnAttack = isWhite? pawnAttackPrecompBlack : pawnAttackPrecompWhite;
                        if ((enemyPawnAttack[fileIndex(col)] & (1 << row)) != 0) threatened -= params[Param.THREAT_BY_PAWN.offset() + 1];
                        threatened += threats[0] * params[Param.THREAT_BY_MINOR.offset()];
                        threatened += threats[1] * params[Param.THREAT_BY_MINOR.offset() + 1];
                        centipawns += term(threatened, isWhite, EvalTerm.PIECE_THREATS.ordinal(), GamePhase.BOTH);
                        phase += 1;

                             if (((row == 7 && col == 2) || (row == 7 && col == 5)) && isWhite) whiteMinorPiecesHome++;
                        else if (((row == 0 && col == 2) || (row == 0 && col == 5)) && !isWhite) blackMinorPiecesHome++;

                        if (isWhite) whiteBishopCount++;
                        else blackBishopCount++;

                        int forward = isWhite? -1 : 1;
                        int penalty = 0;

                        for (int diagCol = -1; diagCol <= 1; diagCol += 2)
                        {
                            int blockingPieces = 0;
                            for (int scanDiagonal = 1; scanDiagonal < 8; scanDiagonal++)
                            {
                                if (!board.inBounds(row + (scanDiagonal * forward), col + (scanDiagonal * diagCol))) break;
                                Piece scanPiece = board.getPiece(row + (scanDiagonal * forward), col + (scanDiagonal * diagCol));

                                if (!scanPiece.isOccupied()) continue;
                                else blockingPieces++;

                                if (blockingPieces > 2) break;
                                if (scanPiece.isWhite() == isWhite)
                                {
                                    if (blockingPieces == 1) penalty += params[Param.BISHOP_LINES.offset()];
                                }
                                else if (scanPiece.getPiece() == 'K') penalty -= (params[Param.BISHOP_LINES.offset() + 1] / blockingPieces);
                                else if (scanPiece.getPiece() == 'Q') penalty -= (params[Param.BISHOP_LINES.offset() + 2] / blockingPieces);
                                else if (scanPiece.getPiece() == 'P') penalty += (params[Param.BISHOP_LINES.offset() + 3] / blockingPieces);
                            }
                        }

                        centipawns += term(-penalty, isWhite, EvalTerm.BISHOP_LINES.ordinal(), GamePhase.BOTH);
                    }
                    else if (currentPiece.getPiece() == 'R')
                    {
                        centipawns += term(params[Param.ROOK_PST.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.BOTH);
                        
                        int mobility = Moves.mobilityCount(board, row, col, Moves.STRAIGHT_R, Moves.STRAIGHT_C, isWhite? Piece.W_ROOK : Piece.B_ROOK, true, threats);
                        midGameScore += term(mobility * params[Param.ROOK_MOBILITY_MG.offset()], isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.MID) * sideMulti;
                        endGameScore += term(mobility * params[Param.ROOK_MOBILITY_EG.offset()], isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.END) * sideMulti;

                        if (threats[2] != 0) 
                        {
                            if (isWhite) { whiteAttackers++; whiteAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 2]; }
                            else { blackAttackers++; blackAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 2]; }
                        }

                        int threatened = 0;
                        int[] enemyPawnAttack = isWhite? pawnAttackPrecompBlack : pawnAttackPrecompWhite;
                        if ((enemyPawnAttack[fileIndex(col)] & (1 << row)) != 0) threatened -= params[Param.THREAT_BY_PAWN.offset() + 2];
                        threatened += threats[1] * params[Param.THREAT_BY_ROOK.offset()];
                        centipawns += term(threatened, isWhite, EvalTerm.PIECE_THREATS.ordinal(), GamePhase.BOTH);

                        // seventh rank bouns
                        if ((isWhite && row == 1) || (!isWhite && row == 6))
                        {
                            int pawnsOn7th = 0;
                            for (int i = 0; i < 8; i++)
                            {
                                if (isWhite)
                                {
                                    if ((pawnPrecompBlack[fileIndex(i)] & (1 << 1)) != 0) pawnsOn7th++;
                                }
                                else
                                {
                                    if ((pawnPrecompWhite[fileIndex(i)] & (1 << 6)) != 0) pawnsOn7th++;
                                }
                            }

                            if (pawnsOn7th > 0)
                            {
                                midGameScore += term(params[Param.ROOK_7TH_PAWN.offset()] * pawnsOn7th, isWhite, EvalTerm.ROOK_ON_SEVENTH.ordinal(), GamePhase.MID) * sideMulti;
                                endGameScore += term(params[Param.ROOK_7TH_PAWN.offset() + 1] * pawnsOn7th, isWhite, EvalTerm.ROOK_ON_SEVENTH.ordinal(), GamePhase.END) * sideMulti;
                            }
                            
                            if (isWhite? blackKingLoc[0] == 0 : whiteKingLoc[0] == 7)
                            {
                                midGameScore += term(params[Param.ROOK_7TH_KING.offset()], isWhite, EvalTerm.ROOK_ON_SEVENTH.ordinal(), GamePhase.MID) * sideMulti;
                                endGameScore += term(params[Param.ROOK_7TH_KING.offset() + 1], isWhite, EvalTerm.ROOK_ON_SEVENTH.ordinal(), GamePhase.END) * sideMulti;
                            }   
                        }

                        // open file
                        int ownPawnFile = isWhite? pawnPrecompWhite[fileIndex(col)] : pawnPrecompBlack[fileIndex(col)];
                        int enemyPawnFile = isWhite? pawnPrecompBlack[fileIndex(col)] : pawnPrecompWhite[fileIndex(col)];
                        if (ownPawnFile == 0)
                        {
                            int fileBonus = (enemyPawnFile == 0)? params[Param.ROOK_OPEN_FILE.offset()] : params[Param.ROOK_OPEN_FILE.offset() + 1];
                            centipawns += term(fileBonus, isWhite, EvalTerm.ROOK_OPEN_FILE.ordinal(), GamePhase.BOTH);
                        }

                        phase += 2;

                        int forward = isWhite? -1 : 1;

                        int penalty = 0;
                        int blockingPieces = 0;
                        for (int scanRow = row + forward; scanRow >= 0 && scanRow <= 7; scanRow += forward)
                        {
                            Piece scanPiece = board.getPiece(scanRow, col);
                            if (!scanPiece.isOccupied()) continue;
                            else blockingPieces++;
                            
                            // can x ray at most 2 pieces (pinned piece & target piece) 
                            if (blockingPieces > 2) break;

                            if (scanPiece.isWhite() == isWhite)
                            {
                                if (blockingPieces == 1) penalty += params[Param.ROOK_FILES.offset()];
                            }
                            else if (scanPiece.getPiece() == 'K') penalty -= (params[Param.ROOK_FILES.offset() + 1] / blockingPieces);
                            else if (scanPiece.getPiece() == 'Q') penalty -= (params[Param.ROOK_FILES.offset() + 2] / blockingPieces);
                            else if (blockingPieces == 1) penalty += params[Param.ROOK_FILES.offset() + 3];
                        }
                    centipawns += term(-penalty, isWhite, EvalTerm.ROOK_FILES.ordinal(), GamePhase.BOTH);
                    }
                    else if (currentPiece.getPiece() == 'Q')
                    {
                        centipawns += term(params[Param.QUEEN_PST.offset() + (Moves.coords(tableRow, col))], isWhite, EvalTerm.PIECE_SQUARES.ordinal(), GamePhase.BOTH);
                        
                        int mobility = Moves.mobilityCount(board, row, col, Moves.QUEEN_R, Moves.QUEEN_C, Piece.EMPTY, true, threats);
                        midGameScore += term(mobility * params[Param.QUEEN_MOBILITY_MG.offset()], isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.MID) * sideMulti;
                        endGameScore += term(mobility * params[Param.QUEEN_MOBILITY_EG.offset()], isWhite, EvalTerm.PIECE_MOBILITY.ordinal(), GamePhase.END) * sideMulti;
                        
                        if (threats[2] != 0) 
                        {
                            if (isWhite) { whiteAttackers++; whiteAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 3]; }
                            else { blackAttackers++; blackAttackUnits += params[Param.KING_ATTACK_WEIGHT.offset() + 3]; }
                        }

                        int threatened = 0;
                        int[] enemyPawnAttack = isWhite? pawnAttackPrecompBlack : pawnAttackPrecompWhite;
                        if ((enemyPawnAttack[fileIndex(col)] & (1 << row)) != 0) threatened -= params[Param.THREAT_BY_PAWN.offset() + 3];
                        centipawns += term(threatened, isWhite, EvalTerm.PIECE_THREATS.ordinal(), GamePhase.BOTH);

                        phase += 4;
                        if (isWhite) whiteHasQueen = true;
                        else blackHasQueen = true;

                             if ((row != 7 || col != 3) && isWhite) whiteQueenMoved = true;
                        else if ((row != 0 || col != 3) && !isWhite) blackQueenMoved = true;
                    }

                    centipawns *= sideMulti;

                    midGameScore += centipawns;
                    endGameScore += centipawns;
                }
            }
        }

        //early queen agro
        if (whiteQueenMoved && whiteMinorPiecesHome >= 2) midGameScore += term(params[Param.EARLY_QUEEN.offset()], true, EvalTerm.EARLY_QUEEN.ordinal(), GamePhase.MID);
        if (blackQueenMoved && blackMinorPiecesHome >= 2) midGameScore -= term(params[Param.EARLY_QUEEN.offset()], false, EvalTerm.EARLY_QUEEN.ordinal(), GamePhase.MID);

        //bishop pair
        if (whiteBishopCount >= 2) { int value = term(params[Param.BISHOP_PAIR.offset()], true, EvalTerm.BISHOP_PAIR.ordinal(), GamePhase.BOTH); midGameScore += value; endGameScore += value; }
        if (blackBishopCount >= 2) { int value = term(params[Param.BISHOP_PAIR.offset()], false, EvalTerm.BISHOP_PAIR.ordinal(), GamePhase.BOTH); midGameScore -= value; endGameScore -= value; }

        //insuficent material
        if (blackPawnCount == 0 && whitePawnCount == 0)
        {
            if (blackMaterialValue <= 300 && whiteMaterialValue <= 300) return 0;
        }



        //mop up check
        if (whiteMaterialValue - blackMaterialValue > 500 && blackMaterialValue < 300) endGameScore += term(evalMopup(blackKingLoc, whiteKingLoc, true), true, EvalTerm.MOP_UP.ordinal(), GamePhase.END);
        else if (blackMaterialValue - whiteMaterialValue > 500 && whiteMaterialValue < 300) endGameScore -= term(-evalMopup(whiteKingLoc, blackKingLoc, false), false, EvalTerm.MOP_UP.ordinal(), GamePhase.END);

        //king safety / endgame king
        midGameScore += kingSafety(board, whiteKingLoc, true);
        endGameScore += term(params[Param.KING_PST_EG.offset() + whiteKingLoc[0] * 8 + whiteKingLoc[1]], true, EvalTerm.ENDGAME_KING.ordinal(), GamePhase.END);

        midGameScore += kingSafety(board, blackKingLoc, false);
        endGameScore -= term(params[Param.KING_PST_EG.offset() + (7 - blackKingLoc[0]) * 8 + blackKingLoc[1]], false, EvalTerm.ENDGAME_KING.ordinal(), GamePhase.END);
        
        // blend middlegame and endgame scores by game phase (24 = all pieces, 0 = no pieces)
        phase = Math.min(phase, 24); // promotions can push phase over 24
        return (midGameScore * phase + endGameScore * (24 - phase)) / 24;
    }

    public static int kingSafety(Board board, int[] kingLoc, boolean isWhite)
    {
        int safetyBonus = 0;
        int sideMulti = isWhite? 1 : -1;
        
        // pawn sheild
        int pawnSheildBonus = 0;
        int pawnsFound = 0;
        for (int col = -1; col <= 1; col++)
        {
            if (!board.inBounds(kingLoc[0], kingLoc[1] + col))
            {
                pawnSheildBonus += params[Param.KING_SHIELD.offset()];
                continue;
            }
            rowScan: for (int row = 1; row <= 2; row++)
            {
                if (board.inBounds(kingLoc[0] - sideMulti * row, kingLoc[1] + col))
                {
                    Piece scanPiece = board.getPiece(kingLoc[0] - sideMulti * row, kingLoc[1] + col);
                    if (scanPiece.getPiece() == 'P' && scanPiece.isWhite() == isWhite)
                    {
                        pawnsFound |= 1 << (col + 1);
                        pawnSheildBonus += params[Param.KING_SHIELD.offset() + 1] / row;
                        break rowScan;
                    }
                }
                else break rowScan;
            }
        }

        // empty file
        int openFilePenalty = 0;
        for (int i = 0; i < 3; i++)
        {
            if ((pawnsFound & 1 << i) != 0) continue;
            int col = i + (kingLoc[1] - 1);
            if (!board.inBounds(0, col)) continue;

            if (isWhite)
            {
                if (pawnPrecompWhite[fileIndex(col)] != 0) continue;
                else if (pawnPrecompBlack[fileIndex(col)] != 0) openFilePenalty += params[Param.KING_OPEN_FILE.offset()];
                else openFilePenalty += params[Param.KING_OPEN_FILE.offset() + 1];
            }
            else
            {
                if (pawnPrecompBlack[fileIndex(col)] != 0) continue;
                else if (pawnPrecompWhite[fileIndex(col)] != 0) openFilePenalty += params[Param.KING_OPEN_FILE.offset()];
                else openFilePenalty += params[Param.KING_OPEN_FILE.offset() + 1];
            }
        }
        
        // king location
        int kingLocBonus = 0;
        kingLocBonus += params[Param.KING_PST_MG.offset() + (isWhite? kingLoc[0] : 7 - kingLoc[0]) * 8 + kingLoc[1]];
        
        // king attack
        int enemyAttackers = isWhite? blackAttackers : whiteAttackers;
        int enemyAttackUnits = isWhite? blackAttackUnits : whiteAttackUnits;
        boolean enemyHasQueen = isWhite? blackHasQueen : whiteHasQueen;
        int kingAttackPenalty = 0;
        if (enemyAttackers >= 2 && enemyHasQueen)
        {
            kingAttackPenalty -= params[Param.KING_DANGER.offset() + Math.min(enemyAttackUnits, 9)];
        }

        // cant castle penalty
        int castlingRightsPenalty = 0;
        if (isWhite) { if (!board.whiteCastled && (!board.whiteCanCastleLong && !board.whiteCanCastleShort)) castlingRightsPenalty = params[Param.CASTLING_RIGHTS.offset()]; } 
        else { if (!board.blackCastled && (!board.blackCanCastleLong && !board.blackCanCastleShort)) castlingRightsPenalty = params[Param.CASTLING_RIGHTS.offset()]; }

        safetyBonus = 
                    term(pawnSheildBonus, isWhite, EvalTerm.KING_SHIELD.ordinal(), GamePhase.MID) + 
                    term(openFilePenalty, isWhite, EvalTerm.KING_OPEN_FILES.ordinal(), GamePhase.MID) + 
                    term(kingLocBonus, isWhite, EvalTerm.KING_SQUARE.ordinal(), GamePhase.MID) +
                    term(castlingRightsPenalty, isWhite, EvalTerm.CASTLING_RIGHTS.ordinal(), GamePhase.MID) +
                    term(kingAttackPenalty, isWhite, EvalTerm.KING_ATTACK.ordinal(), GamePhase.MID);
        
        return safetyBonus * sideMulti;
    }

    public static int evalMopup(int[] lossingkingLoc, int[] winningkingLoc, boolean whiteWinning)
    {
        int middleDistanceRow = Math.min(Math.abs(3 - lossingkingLoc[0]), Math.abs(4 - lossingkingLoc[0]));
        int middleDistanceCol = Math.min(Math.abs(3 - lossingkingLoc[1]), Math.abs(4 - lossingkingLoc[1]));
        int centerDistance = Math.max(middleDistanceCol, middleDistanceRow);

        int kingDistanceRow = Math.abs(winningkingLoc[0] - lossingkingLoc[0]);
        int kingDistanceCol = Math.abs(winningkingLoc[1] - lossingkingLoc[1]);
        int kingDistance = Math.max(kingDistanceRow, kingDistanceCol);

        int bonus = centerDistance * params[Param.MOP_UP.offset()] + (7 - kingDistance) * params[Param.MOP_UP.offset() + 1];
        return bonus * ((whiteWinning)? 1 : -1);
    }

    public static String getEvalBreakDown (int eval)
    {
        StringBuilder result = new StringBuilder();
        int total = 0;
        int whiteMiddleGame = 0;
        int whiteEndGame = 0;
        int blackMiddleGame = 0;
        int blackEndGame = 0;

        String headerFormat = "%-19s %7s %7s %7s%n";
        String rowFormat    = "%-19s %7.2f %7.2f %+7.2f%n";

        result.append(String.format("phase: %d/24%n", phase));
        result.append(String.format(headerFormat, "term", "white", "black", "net"));
        result.append("-".repeat(40) + "\n");

        for (EvalTerm term : EvalTerm.values())
        {
            int wmg = evalBreakDown[term.ordinal()][0][0];
            int weg = evalBreakDown[term.ordinal()][0][1];
            int bmg = evalBreakDown[term.ordinal()][1][0];
            int beg = evalBreakDown[term.ordinal()][1][1];

            whiteMiddleGame += wmg;
            whiteEndGame += weg;
            blackMiddleGame += bmg;
            blackEndGame += beg;

            double white = (wmg * phase + weg * (24 - phase)) / 2400.0;
            double black = (bmg * phase + beg * (24 - phase)) / 2400.0;
            double net = white - black;
            result.append(String.format(rowFormat, (term.ordinal() + 1) + ". " + term.getName(), white, black, net));
        }

        total = ((whiteMiddleGame - blackMiddleGame) * phase + (whiteEndGame - blackEndGame) * (24 - phase)) / 24;
        result.append("-".repeat(40) + "\n");
        result.append(String.format("%-19s %15s %+7.2f   (matches evalBoard: %s)%n", "total", "", total / 100.0, total == eval? "yes" : "no"));
        return result.toString();
    }
}
