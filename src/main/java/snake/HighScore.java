package snake;

import javax.microedition.rms.RecordStore;

/**
 * Keeps the best score in a one-record store. Every RMS call is guarded:
 * a phone that refuses the store (or has no space) should still play.
 */
final class HighScore {

    private static final String STORE = "snake-hi";

    private HighScore() {
    }

    static int read() {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(STORE, true);
            if (rs.getNumRecords() == 0) {
                return 0;
            }
            byte[] data = rs.getRecord(1);
            return Integer.parseInt(new String(data));
        } catch (Throwable t) {
            return 0;
        } finally {
            close(rs);
        }
    }

    static void write(int score) {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(STORE, true);
            byte[] data = Integer.toString(score).getBytes();
            if (rs.getNumRecords() == 0) {
                rs.addRecord(data, 0, data.length);
            } else {
                rs.setRecord(1, data, 0, data.length);
            }
        } catch (Throwable t) {
            // Ignore: the score just will not survive a restart.
        } finally {
            close(rs);
        }
    }

    private static void close(RecordStore rs) {
        if (rs != null) {
            try {
                rs.closeRecordStore();
            } catch (Throwable t) {
                // Nothing useful to do here.
            }
        }
    }
}
