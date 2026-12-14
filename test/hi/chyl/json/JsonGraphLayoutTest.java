package hi.chyl.json;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.*;

public class JsonGraphLayoutTest {
    private void mouse(JsonGraphCanvas canvas, int id, int x, int y, int clicks) {
        canvas.dispatchEvent(new MouseEvent(canvas, id, 0, 0, x, y, clicks, false, MouseEvent.BUTTON1));
    }

    private void drag(JsonGraphCanvas canvas, int x, int y, int toX, int toY) {
        mouse(canvas, MouseEvent.MOUSE_PRESSED, x, y, 1);
        mouse(canvas, MouseEvent.MOUSE_DRAGGED, toX, toY, 0);
        mouse(canvas, MouseEvent.MOUSE_RELEASED, toX, toY, 1);
    }

    private int cursorAt(JsonGraphCanvas canvas, int x, int y) {
        mouse(canvas, MouseEvent.MOUSE_MOVED, x, y, 0);
        return canvas.getCursor().getType();
    }

    @Test public void cardResizeGivesWidthToValueAndDividerResizesOnlyItsOwnColumns() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JsonGraphCanvas canvas = new JsonGraphCanvas(node -> { }, node -> fail("Unexpected edit"),
                    (from, to) -> fail("Unexpected field move"));
            JViewport viewport = new JViewport();
            viewport.setView(canvas);
            viewport.setSize(900, 600);
            canvas.setSize(900, 600);
            String json = "{\"group\":{\"name\":\"a long value\"},\"other\":true}";
            canvas.display(new GraphNode(GraphNode.parse(json)), null);

            // Root starts at x=24, child at x=314. Both start with a 104 px key column.
            drag(canvas, 242, 123, 302, 123);
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 128, 70));
            assertEquals(Cursor.SE_RESIZE_CURSOR, cursorAt(canvas, 302, 123));
            Dimension extent = canvas.getPreferredSize();
            drag(canvas, 130, 70, 170, 90); // grab just off the line
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 168, 95));
            assertEquals(Cursor.DEFAULT_CURSOR, cursorAt(canvas, 128, 70));
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 418, 70));
            assertEquals(Cursor.SE_RESIZE_CURSOR, cursorAt(canvas, 302, 123));
            assertEquals(extent, canvas.getPreferredSize());
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 168, 70, 2);

            canvas.display(new GraphNode(GraphNode.parse(json)), null);
            canvas.zoomTo(1.5);
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 252, 105));
            drag(canvas, 252, 105, 282, 105);
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 282, 105));
            drag(canvas, 453, 184, 600, 184);
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 282, 105));
            // Shrinking stops when the value reaches its minimum width.
            drag(canvas, 600, 184, 80, 184);
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 282, 105));
            assertEquals(Cursor.SE_RESIZE_CURSOR, cursorAt(canvas, 342, 184));
            canvas.resetLayout();
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 188, 105));
            assertEquals(Cursor.E_RESIZE_CURSOR, cursorAt(canvas, 196, 105));
            assertEquals(Cursor.DEFAULT_CURSOR, cursorAt(canvas, 187, 105));
            assertEquals(Cursor.DEFAULT_CURSOR, cursorAt(canvas, 197, 105));
        });
    }

    @Test public void layoutGesturesSurviveRefreshAndNeverReparent() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<GraphNode> hit = new AtomicReference<>();
            JsonGraphCanvas canvas = new JsonGraphCanvas(node -> { }, hit::set, (from, to) -> fail("Layout wrote JSON"));
            JViewport viewport = new JViewport();
            viewport.setView(canvas);
            viewport.setSize(900, 600);
            canvas.setSize(900, 600);
            String json = "{\"group\":{\"first\":1,\"second\":2},\"last\":3}";
            GraphNode doc = new GraphNode(GraphNode.parse(json));
            canvas.display(doc, null);
            drag(canvas, 330, 42, 390, 142); // move group header
            drag(canvas, 590, 223, 710, 196); // enlarge width, shrink height to one visible row
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 680, 168, 2);
            assertEquals("first", hit.get().key);
            mouse(canvas, MouseEvent.MOUSE_PRESSED, 407, 195, 1); // next page
            mouse(canvas, MouseEvent.MOUSE_RELEASED, 407, 195, 1);
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 680, 168, 2);
            assertEquals("second", hit.get().key);
            canvas.display(null, "正在更新");
            canvas.display(new GraphNode(GraphNode.parse(json)), null);
            canvas.zoomTo(1.5);
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 1020, 252, 2);
            assertEquals("first", hit.get().key);
            canvas.resetLayout();
            hit.set(null);
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 1020, 252, 2);
            assertNull(hit.get());
            mouse(canvas, MouseEvent.MOUSE_CLICKED, 495, 63, 2);
            assertEquals("group", hit.get().key);
            assertEquals(json, doc.value.toString());
        });
    }
}
