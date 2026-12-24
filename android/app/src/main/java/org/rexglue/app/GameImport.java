package org.rexglue.app;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

// Installs the game on the phone from a folder the player copied from the PC (the extracted game: default.xex and
// everything beside it), read through the system's folder picker. A file already in place is skipped, so a stopped
// install picks up where it was.
final class GameImport {

    // progress, read by the launcher while run() works on its own thread
    static volatile long sDone, sTotal;

    static final class Item {
        final Uri uri;
        final File dest;
        final long size;
        Item(Uri uri, File dest, long size) { this.uri = uri; this.dest = dest; this.size = size; }
    }

    static final class Plan {
        final List<Item> items = new ArrayList<>();
        long total;
    }

    private static final class Doc {
        String id, name, mime;
        long size;
        boolean dir() { return DocumentsContract.Document.MIME_TYPE_DIR.equals(mime); }
    }

    private static List<Doc> children(ContentResolver cr, Uri tree, String parent) {
        List<Doc> out = new ArrayList<>();
        Uri uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent);
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE};
        try (Cursor c = cr.query(uri, cols, null, null, null)) {
            while (c != null && c.moveToNext()) {
                Doc d = new Doc();
                d.id = c.getString(0);
                d.name = c.getString(1);
                d.mime = c.getString(2);
                d.size = c.isNull(3) ? 0 : c.getLong(3);
                out.add(d);
            }
        }
        return out;
    }

    private static boolean hasXex(List<Doc> docs) {
        for (Doc d : docs) if (!d.dir() && d.name != null && d.name.equalsIgnoreCase("default.xex")) return true;
        return false;
    }

    // The game folder in what was picked: the folder itself, or one folder inside it holding default.xex.
    // Returns null when there is no game there.
    static Plan plan(ContentResolver cr, Uri tree, File dest) {
        String root = DocumentsContract.getTreeDocumentId(tree);
        List<Doc> top = children(cr, tree, root);
        String game = null;
        if (hasXex(top)) {
            game = root;
        } else {
            for (Doc d : top) {
                if (d.dir() && hasXex(children(cr, tree, d.id))) {
                    game = d.id;
                    break;
                }
            }
        }
        if (game == null) return null;
        Plan p = new Plan();
        walk(cr, tree, game, dest, "", p);
        return p;
    }

    private static void walk(ContentResolver cr, Uri tree, String id, File dest, String rel, Plan p) {
        for (Doc d : children(cr, tree, id)) {
            String path = rel.isEmpty() ? d.name : rel + "/" + d.name;
            if (d.dir()) {
                walk(cr, tree, d.id, dest, path, p);
                continue;
            }
            p.items.add(new Item(DocumentsContract.buildDocumentUriUsingTree(tree, d.id), new File(dest, path), d.size));
            p.total += d.size;
        }
    }

    // bytes still to write
    static long needed(Plan p) {
        long n = 0;
        for (Item it : p.items) if (!done(it)) n += it.size;
        return n;
    }

    private static boolean done(Item it) {
        return it.dest.isFile() && it.dest.length() == it.size;
    }

    static void run(ContentResolver cr, Plan p) throws IOException {
        sTotal = p.total;
        sDone = 0;
        byte[] buf = new byte[1 << 20];
        for (Item it : p.items) {
            long base = sDone;
            if (done(it)) {
                sDone = base + it.size;
                continue;
            }
            File parent = it.dest.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs())
                throw new IOException("cannot make " + parent);
            File part = new File(it.dest.getPath() + ".part");
            try (InputStream in = cr.openInputStream(it.uri); OutputStream out = new FileOutputStream(part)) {
                if (in == null) throw new IOException("cannot read " + it.dest.getName());
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                    sDone += n;
                }
            }
            if (it.dest.exists() && !it.dest.delete()) throw new IOException("cannot replace " + it.dest);
            if (!part.renameTo(it.dest)) throw new IOException("cannot write " + it.dest);
            sDone = base + it.size;
        }
        sDone = p.total;
    }
}
