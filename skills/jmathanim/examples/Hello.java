package examples;

import com.jmathanim.enums.AnchorType;
import com.jmathanim.enums.ScreenAnchor;
import com.jmathanim.core.Scene2D;
import com.jmathanim.mathobjects.shapes.Shape;
import com.jmathanim.mathobjects.text.TextMathObject;

/** The smallest useful scene: a title, a box and a label, revealed one after another. */
public class Hello extends Scene2D {

    @Override
    public void setupSketch() {
        // "-Dpreview=true" renders a small, fast video for checking; otherwise full HD.
        config.parseFile(Boolean.getBoolean("preview") ? "fast.xml" : "#production.xml");
        config.parseFile("#light.xml");
    }

    @Override
    public void runSketch() throws Exception {
        TextMathObject title = TextMathObject.make("Hello, JMathAnim", 0.092).setFont("Arial");
        title.stack().withGaps(0.05).toScreen(ScreenAnchor.UPPER);

        Shape box = Shape.square().scale(0.6).setDrawColor("steelblue").setFillColor("#DCE9F5").setThickness(4);
        TextMathObject label = TextMathObject.make("a square", 0.058).setFont("Arial");
        label.stack().withDestinyAnchor(AnchorType.CENTER).toObject(box);

        play.showCreation(3, title);
        play.showCreation(2, box);
        play.fadeIn(1, label);
        waitSeconds(1);
    }

    public static void main(String[] args) {
        new Hello().execute();
    }
}
