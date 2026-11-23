import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Main window of the simulator, styled like a desktop operating system
 * (wallpaper background, lock-screen style clock and quote, translucent
 * app tiles, taskbar with a Start-menu style power button).
 *
 * The home screen is laid out with PROPORTIONS of the window (taken from the
 * hand-drawn sketch), so it scales when the window is resized:
 *
 *   left   : title, clock, quote + source
 *   right  : 2 x 4 grid of module tiles (title, short description, play button)
 *   bottom : taskbar with the power button at the far left
 *
 * The quote is drawn in Libre Baskerville. The font files are looked up in
 * this order: classpath "/fonts/", then a "fonts" folder next to where the
 * program is started, then an installed "Libre Baskerville", then Georgia /
 * the default serif font.
 *
 * Module panels are created lazily the first time they are opened and are
 * wrapped with a top bar that contains a "Back to Menu" button.
 */
public class MainMenu extends JFrame {

    private static final String HOME_CARD = "HOME";
    private static final String FONT_FAMILY = "Segoe UI";

    // Quote shown on the home screen - change these or call setQuote(...).
    private static final String DEFAULT_QUOTE =
            "“Prepares my hands for war and fingers for battle”";
    private static final String DEFAULT_QUOTE_SOURCE = "Psalm 144";

    // OS-style palette
    private static final Color WALLPAPER_TOP = new Color(0x07142E);
    private static final Color WALLPAPER_BOTTOM = new Color(0x123C85);
    private static final Color ACCENT = new Color(0x0078D4);
    private static final Color ACCENT_LIGHT = new Color(0x60CDFF);
    private static final Color TEXT_SOFT = new Color(0xD5E2F7);
    private static final Color QUOTE_TEXT = new Color(0xEAF1FF);
    private static final Color TILE_DESC = new Color(0xC3D3EE);

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);
    private final Map<String, JPanel> loadedModules = new HashMap<String, JPanel>();
    private final List<ModuleInfo> modules = new ArrayList<ModuleInfo>();

    private HomePanel homePanel;

    public MainMenu() {
        super("Operating System Simulator");
        registerModules();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1180, 720);
        setLocationRelativeTo(null);

        homePanel = new HomePanel();
        cardContainer.setBackground(UIStyles.BACKGROUND);
        cardContainer.add(homePanel, HOME_CARD);
        setContentPane(cardContainer);
        showHome();
    }

    /** Sets the quote shown on the home screen. */
    public void setQuote(String text, String source) {
        homePanel.setQuote(text, source);
    }

    // ------------------------------------------------------------------
    // Module registry
    // ------------------------------------------------------------------

    private void registerModules() {
        modules.add(new ModuleInfo("CPU_SCHEDULING", "CPU Scheduling",
                "FCFS, SJF, Priority and Round Robin", 2));
        modules.add(new ModuleInfo("BANKERS", "Banker's Algorithm",
                "Safety check and safe sequence", 3));
        modules.add(new ModuleInfo("PAGING", "Paging",
                "Page table and address translation", 4));
        modules.add(new ModuleInfo("PAGE_REPLACEMENT", "Page Replacement",
                "FIFO, LRU and Optimal", 5));
        modules.add(new ModuleInfo("SEGMENTATION", "Segmentation",
                "Segment table and bounds checking", 6));
        modules.add(new ModuleInfo("FRAGMENTATION", "Fragmentation",
                "First, Best and Worst Fit", 7));
        modules.add(new ModuleInfo("DISK_SCHEDULING", "Disk Scheduling",
                "FCFS, SSTF, SCAN and LOOK", 8));
        modules.add(new ModuleInfo("MULTIPROGRAMMING", "Multiprogramming",
                "Memory usage, utilization and queues", 9));
    }

    /** Creates the panel for a module. */
    private JPanel createModulePanel(ModuleInfo info) {
        switch (info.key) {
            case "CPU_SCHEDULING":
                return new CPUSchedulingPanel();
            case "BANKERS":
                return new BankersAlgorithmPanel();
            case "PAGING":
                return new PagingPanel();
            case "PAGE_REPLACEMENT":
                return new PageReplacementPanel();
            case "SEGMENTATION":
                return new SegmentationPanel();
            case "FRAGMENTATION":
                return new FragmentationPanel();
            case "DISK_SCHEDULING":
                return new DiskSchedulingPanel();
            case "MULTIPROGRAMMING":
                return new MultiprogrammingPanel();
            default:
                return createNotBuiltYetPanel(info);
        }
    }

    // ------------------------------------------------------------------
    // Home screen ("desktop")
    // ------------------------------------------------------------------

    /**
     * The desktop. Paints a wallpaper and positions every element using
     * fractions of its own width/height (measured from the sketch).
     */
    private class HomePanel extends JPanel {

        private final JLabel titleLabel = new JLabel("Operating System");
        private final JLabel clockLabel = new JLabel(currentTime());
        private final QuoteView quoteView = new QuoteView(DEFAULT_QUOTE, DEFAULT_QUOTE_SOURCE);
        private final PowerButton powerButton = new PowerButton();
        private final TaskBar taskBar = new TaskBar();
        private final TileGridPanel grid = new TileGridPanel(4, 2, 16);

        HomePanel() {
            super(null);
            setOpaque(true);

            titleLabel.setForeground(Color.WHITE);
            titleLabel.setHorizontalAlignment(SwingConstants.LEFT);

            clockLabel.setForeground(Color.WHITE);
            clockLabel.setHorizontalAlignment(SwingConstants.LEFT);
            new Timer(1000, e -> clockLabel.setText(currentTime())).start();

            powerButton.setToolTipText("Exit");
            powerButton.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    dispose();
                }
            });

            grid.setOpaque(false);
            for (ModuleInfo info : modules) {
                grid.add(buildModuleTile(info));
            }

            add(titleLabel);
            add(clockLabel);
            add(quoteView);
            add(powerButton);   // added before the taskbar so it paints on top of it
            add(grid);
            add(taskBar);
        }

        void setQuote(String text, String source) {
            quoteView.setQuote(text, source);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(1180, 720);
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            // --- Taskbar (full width, along the bottom edge) ---
            int barH = Math.max(46, (int) (h * 0.07));
            taskBar.setBounds(0, h - barH, w, barH);

            // Everything else is positioned inside the desktop area above the taskbar
            h = h - barH;

            // --- Title (sketch: top-left) ---
            applyFont(titleLabel, Font.BOLD, h * 0.075f);
            titleLabel.setBounds((int) (w * 0.08), (int) (h * 0.09), (int) (w * 0.45), (int) (h * 0.12));

            // --- Clock (sketch: big, directly below the title) ---
            applyFont(clockLabel, Font.PLAIN, h * 0.115f);
            clockLabel.setBounds((int) (w * 0.08), (int) (h * 0.23), (int) (w * 0.45), (int) (h * 0.16));

            // --- Quote + source (sketch: left-middle). The text picks the largest
            //     font size (up to the max) that fits the box, wrapped over several lines.
            quoteView.setMaxFontSize(h * 0.06f);
            quoteView.setBounds((int) (w * 0.06), (int) (h * 0.43), (int) (w * 0.37), (int) (h * 0.42));

            // --- Power button (bottom-left corner, sitting in the taskbar like a Start button) ---
            int power = barH - 12;
            powerButton.setBounds(8, h + (barH - power) / 2, power, power);

            // --- Module grid (sketch: right side, ~51% -> 93% of the width) ---
            grid.setBounds((int) (w * 0.51), (int) (h * 0.07), (int) (w * 0.42), (int) (h * 0.88));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            // Wallpaper
            g2.setPaint(new GradientPaint(0, 0, WALLPAPER_TOP, w, h, WALLPAPER_BOTTOM));
            g2.fillRect(0, 0, w, h);

            // Soft "bloom" glows, like a modern OS wallpaper
            paintGlow(g2, w * 0.78f, h * 0.30f, w * 0.55f, new Color(0x3C, 0x8C, 0xFF, 110));
            paintGlow(g2, w * 0.15f, h * 0.95f, w * 0.45f, new Color(0x7A, 0x4B, 0xE0, 70));
            g2.dispose();
        }

        private void paintGlow(Graphics2D g2, float cx, float cy, float radius, Color color) {
            Color clear = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
            g2.setPaint(new RadialGradientPaint(cx, cy, radius, new float[]{0f, 1f},
                    new Color[]{color, clear}));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }

        private void applyFont(JLabel label, int style, float size) {
            int px = Math.max(12, Math.round(size));
            Font f = label.getFont();
            if (f == null || f.getSize() != px || f.getStyle() != style) {
                label.setFont(new Font(FONT_FAMILY, style, px));
            }
        }
    }

    private JPanel buildModuleTile(final ModuleInfo info) {
        final Tile tile = new Tile(info.title, info.description);
        tile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        MouseAdapter listener = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openModule(info);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                tile.setHover(true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                // Ignore exits caused by moving onto a child inside the same tile
                Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), tile);
                if (!tile.contains(p)) {
                    tile.setHover(false);
                }
            }
        };
        attachListener(tile, listener);
        return tile;
    }

    private void attachListener(Component component, MouseAdapter listener) {
        component.addMouseListener(listener);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                attachListener(child, listener);
            }
        }
    }

    private static String currentTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    // ------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------

    private void openModule(ModuleInfo info) {
        JPanel wrapper = loadedModules.get(info.key);
        if (wrapper == null) {
            wrapper = wrapModule(info, createModulePanel(info));
            loadedModules.put(info.key, wrapper);
            cardContainer.add(wrapper, info.key);
        }
        cardLayout.show(cardContainer, info.key);
        setTitle("Operating System Simulator - " + info.title);
    }

    private void showHome() {
        cardLayout.show(cardContainer, HOME_CARD);
        setTitle("Operating System Simulator");
    }

    /** Adds a top bar with a Back button and the module title above a module panel. */
    private JPanel wrapModule(ModuleInfo info, JPanel content) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(UIStyles.BACKGROUND);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(UIStyles.PRIMARY_DARK);
        topBar.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        JButton back = UIStyles.createSecondaryButton("← Back to Menu");
        back.addActionListener(e -> showHome());

        JLabel title = new JLabel(info.title);
        title.setFont(UIStyles.HEADING_FONT);
        title.setForeground(Color.WHITE);
        title.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));

        topBar.add(back, BorderLayout.WEST);
        topBar.add(title, BorderLayout.CENTER);

        wrapper.add(topBar, BorderLayout.NORTH);
        wrapper.add(content, BorderLayout.CENTER);
        return wrapper;
    }

    /** Page shown for modules whose panel has not been built yet. */
    private JPanel createNotBuiltYetPanel(ModuleInfo info) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UIStyles.BACKGROUND);

        JPanel box = UIStyles.createTitledPanel(info.title);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createCompoundBorder(
                box.getBorder(), BorderFactory.createEmptyBorder(16, 32, 16, 32)));

        JLabel line1 = UIStyles.createLabel("This module has not been built yet.");
        JLabel line2 = UIStyles.createMutedLabel("It will be added in PART " + info.part + " of the project.");
        line1.setAlignmentX(Component.CENTER_ALIGNMENT);
        line2.setAlignmentX(Component.CENTER_ALIGNMENT);
        box.add(line1);
        box.add(Box.createRigidArea(new Dimension(0, 8)));
        box.add(line2);

        panel.add(box);
        return panel;
    }

    // ------------------------------------------------------------------
    // Fonts
    // ------------------------------------------------------------------

    /** Loads Libre Baskerville (bundled TTF files if present) with sensible fallbacks. */
    private static final class Fonts {
        private static final Font ITALIC = load("LibreBaskerville-Italic.ttf", Font.ITALIC);
        private static final Font REGULAR = load("LibreBaskerville-Regular.ttf", Font.PLAIN);

        static Font italic(float size) {
            return ITALIC.deriveFont(size);
        }

        static Font regular(float size) {
            return REGULAR.deriveFont(size);
        }

        private static Font load(String file, int style) {
            Font f = fromFile(file);
            return f != null ? f : installed(style);
        }

        private static Font fromFile(String file) {
            InputStream in = null;
            try {
                in = MainMenu.class.getResourceAsStream("/fonts/" + file);
                if (in == null) {
                    File ff = new File("fonts", file);
                    if (ff.isFile()) {
                        in = new FileInputStream(ff);
                    }
                }
                if (in == null) {
                    return null;
                }
                Font f = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                return f;
            } catch (Exception e) {
                return null;
            } finally {
                if (in != null) {
                    try {
                        in.close();
                    } catch (Exception ignored) {
                        // nothing to do
                    }
                }
            }
        }

        private static Font installed(int style) {
            Set<String> available = new HashSet<String>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String name : new String[]{"Libre Baskerville", "Baskerville", "Georgia", "Times New Roman"}) {
                if (available.contains(name)) {
                    return new Font(name, style, 1);
                }
            }
            return new Font(Font.SERIF, style, 1);
        }
    }

    /** Greedy word wrap using the given font metrics. */
    private static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<String>();
        for (String paragraph : text.split("\n")) {
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.split("\\s+")) {
                if (word.isEmpty()) {
                    continue;
                }
                String attempt = current.length() == 0 ? word : current + " " + word;
                if (current.length() > 0 && fm.stringWidth(attempt) > width) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(attempt);
                }
            }
            lines.add(current.toString());
        }
        return lines;
    }

    private static void applyTextHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    // ------------------------------------------------------------------
    // Custom components
    // ------------------------------------------------------------------

    /**
     * The quote block: the quote in Libre Baskerville Italic, wrapped over
     * several lines, with the source indented underneath. The font size is the
     * largest one (up to maxFontSize) for which everything fits in the bounds.
     */
    private static class QuoteView extends JComponent {
        private String quote;
        private String source;
        private float maxFontSize = 36f;

        QuoteView(String quote, String source) {
            this.quote = quote;
            this.source = source;
            setOpaque(false);
        }

        void setQuote(String quote, String source) {
            this.quote = quote;
            this.source = source;
            repaint();
        }

        void setMaxFontSize(float size) {
            if (Math.abs(size - maxFontSize) > 0.01f) {
                maxFontSize = size;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyTextHints(g2);
            int w = getWidth();
            int h = getHeight();

            Font quoteFont = null;
            Font sourceFont = null;
            List<String> lines = null;
            int lineStep = 0;
            int gap = 0;

            for (float size = maxFontSize; size >= 12f; size -= 1f) {
                quoteFont = Fonts.italic(size);
                sourceFont = Fonts.regular(size * 0.58f);
                FontMetrics qfm = g2.getFontMetrics(quoteFont);
                FontMetrics sfm = g2.getFontMetrics(sourceFont);
                lines = wrap(quote, qfm, w);
                lineStep = Math.round(size * 1.5f);
                gap = Math.round(size * 0.45f);
                int total = (lines.size() - 1) * lineStep + qfm.getHeight() + gap + sfm.getHeight();
                if (total <= h) {
                    break;
                }
            }
            if (lines == null) {
                g2.dispose();
                return;
            }

            FontMetrics qfm = g2.getFontMetrics(quoteFont);
            FontMetrics sfm = g2.getFontMetrics(sourceFont);

            g2.setFont(quoteFont);
            g2.setColor(QUOTE_TEXT);
            int y = qfm.getAscent();
            for (String line : lines) {
                g2.drawString(line, 0, y);
                y += lineStep;
            }

            // Source, indented under the quote (as in the sketch)
            g2.setFont(sourceFont);
            g2.setColor(ACCENT_LIGHT);
            int sourceY = y - lineStep + qfm.getDescent() + gap + sfm.getAscent();
            g2.drawString("— " + source, Math.round(w * 0.22f), sourceY);
            g2.dispose();
        }
    }

    /** Small wrapped text that shrinks (down to a minimum) until it fits its box. */
    private static class FitText extends JComponent {
        private final String text;
        private final int maxLines;
        private float maxSize = 12f;
        private final float minSize = 9f;

        FitText(String text, int maxLines) {
            this.text = text;
            this.maxLines = maxLines;
            setOpaque(false);
        }

        void setMaxSize(float size) {
            if (Math.abs(size - maxSize) > 0.01f) {
                maxSize = size;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            applyTextHints(g2);
            int w = getWidth();
            int h = getHeight();

            Font font = null;
            List<String> lines = null;
            int lineStep = 0;
            for (float size = maxSize; size >= minSize; size -= 0.5f) {
                font = new Font(FONT_FAMILY, Font.PLAIN, 1).deriveFont(size);
                FontMetrics fm = g2.getFontMetrics(font);
                lines = wrap(text, fm, w);
                lineStep = Math.round(size * 1.3f);
                int total = (lines.size() - 1) * lineStep + fm.getHeight();
                if (lines.size() <= maxLines && total <= h) {
                    break;
                }
            }
            if (lines == null) {
                g2.dispose();
                return;
            }

            FontMetrics fm = g2.getFontMetrics(font);
            int total = (lines.size() - 1) * lineStep + fm.getHeight();
            int y = (h - total) / 2 + fm.getAscent();
            g2.setFont(font);
            g2.setColor(TILE_DESC);
            for (String line : lines) {
                g2.drawString(line, 0, y);
                y += lineStep;
            }
            g2.dispose();
        }
    }

    /**
     * Lays out its children as a rows x cols grid of equal, slightly elongated
     * (wider than tall) tiles, centered in the available space.
     */
    private static class TileGridPanel extends JPanel {
        private static final double MAX_ASPECT = 1.9; // max width / height of a tile

        private final int rows;
        private final int cols;
        private final int gap;

        TileGridPanel(int rows, int cols, int gap) {
            super(null);
            this.rows = rows;
            this.cols = cols;
            this.gap = gap;
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            int h = getHeight();
            int cellW = Math.max(0, (w - gap * (cols - 1)) / cols);
            int cellH = Math.max(0, (h - gap * (rows - 1)) / rows);
            cellW = Math.min(cellW, (int) (cellH * MAX_ASPECT)); // don't get too wide
            cellH = Math.min(cellH, cellW);                       // don't get taller than wide
            int totalW = cellW * cols + gap * (cols - 1);
            int totalH = cellH * rows + gap * (rows - 1);
            int x0 = (w - totalW) / 2;
            int y0 = (h - totalH) / 2;
            Component[] children = getComponents();
            for (int i = 0; i < children.length; i++) {
                int r = i / cols;
                int c = i % cols;
                children[i].setBounds(x0 + c * (cellW + gap), y0 + r * (cellH + gap), cellW, cellH);
            }
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(cols * 220 + gap * (cols - 1), rows * 120 + gap * (rows - 1));
        }
    }

    /** Windows-style taskbar: a translucent dark strip along the bottom of the desktop. */
    private static class TaskBar extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(8, 16, 36, 225));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(255, 255, 255, 45));
            g2.fillRect(0, 0, getWidth(), 1);
            g2.dispose();
        }
    }

    /**
     * One app tile: translucent rounded rectangle with the module name, a thin
     * divider, a short description and a play button. Everything inside scales
     * with the tile size.
     */
    private static class Tile extends JPanel {
        private final String text;
        private final JLabel titleLabel = new JLabel();
        private final FitText description;
        private final PlayButton play = new PlayButton();
        private boolean hover;
        private int lastSize = -1;

        Tile(String text, String descriptionText) {
            super(new BorderLayout(0, 6));
            this.text = text;
            this.description = new FitText(descriptionText, 3);
            setOpaque(false);

            titleLabel.setForeground(Color.WHITE);
            titleLabel.setVerticalAlignment(SwingConstants.TOP);

            JComponent divider = new JComponent() {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(new Color(255, 255, 255, 70));
                    g.fillRect(0, 0, getWidth(), 1);
                }
            };
            divider.setPreferredSize(new Dimension(1, 2));

            JPanel top = new JPanel(new BorderLayout(0, 6));
            top.setOpaque(false);
            top.add(titleLabel, BorderLayout.CENTER);
            top.add(divider, BorderLayout.SOUTH);

            // Bottom row: description on the left, play button on the right
            JPanel playHolder = new JPanel(new GridBagLayout());
            playHolder.setOpaque(false);
            playHolder.add(play);

            JPanel bottomRow = new JPanel(new BorderLayout(10, 0));
            bottomRow.setOpaque(false);
            bottomRow.add(description, BorderLayout.CENTER);
            bottomRow.add(playHolder, BorderLayout.EAST);

            add(top, BorderLayout.NORTH);
            add(bottomRow, BorderLayout.CENTER);
        }

        void setHover(boolean hover) {
            if (this.hover != hover) {
                this.hover = hover;
                repaint();
            }
        }

        @Override
        public void doLayout() {
            int w = getWidth();
            int h = getHeight();
            int size = w * 10000 + h; // changes when either dimension changes
            if (w > 0 && h > 0 && size != lastSize) {
                lastSize = size;
                int s = Math.min(w, h); // scale with the shorter side so wide tiles don't get huge text
                int pad = Math.max(10, s / 9);
                setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));
                int fontPx = Math.max(13, Math.round(s * 0.115f));
                titleLabel.setFont(new Font(FONT_FAMILY, Font.BOLD, fontPx));
                titleLabel.setText("<html><div style='width:" + (w - pad * 2 - 6) + "px'>" + text + "</div></html>");
                int btn = Math.max(30, Math.round(s * 0.27f));
                play.setPreferredSize(new Dimension(btn, btn));
                description.setMaxSize(Math.max(11f, s * 0.105f));
            }
            super.doLayout();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            int arc = Math.max(12, Math.min(w, h) / 8);

            g2.setColor(hover ? new Color(255, 255, 255, 52) : new Color(255, 255, 255, 30));
            g2.fillRoundRect(0, 0, w, h, arc, arc);

            g2.setStroke(new BasicStroke(hover ? 2f : 1f));
            g2.setColor(hover ? ACCENT_LIGHT : new Color(255, 255, 255, 70));
            g2.drawRoundRect(0, 0, w, h, arc, arc);
            g2.dispose();
        }
    }

    /** Small rounded square with a play triangle. Clicks are handled by the tile. */
    private static class PlayButton extends JComponent {
        PlayButton() {
            setPreferredSize(new Dimension(38, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(ACCENT);
            g2.fillRoundRect(0, 0, w, h, 10, 10);
            g2.setColor(Color.WHITE);
            int[] xs = {w * 38 / 100, w * 38 / 100, w * 70 / 100};
            int[] ys = {h * 28 / 100, h * 72 / 100, h / 2};
            g2.fillPolygon(xs, ys, 3);
            g2.dispose();
        }
    }

    /** Rounded red square with a power icon (like the Start menu power button). */
    private static class PowerButton extends JComponent {
        PowerButton() {
            setPreferredSize(new Dimension(48, 48));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(new Color(0xC42B1C));
            g2.fillRoundRect(0, 0, w, h, 12, 12);

            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(Math.max(2.5f, w / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double cx = w / 2.0;
            double cy = h / 2.0 + 1;
            double r = Math.min(w, h) * 0.26;
            g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, 120, 300, Arc2D.OPEN));
            g2.draw(new Line2D.Double(cx, cy - r - 3, cx, cy - 1));
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------
    // Module description holder
    // ------------------------------------------------------------------

    private static class ModuleInfo {
        final String key;
        final String title;
        final String description;
        final int part;

        ModuleInfo(String key, String title, String description, int part) {
            this.key = key;
            this.title = title;
            this.description = description;
            this.part = part;
        }
    }
}