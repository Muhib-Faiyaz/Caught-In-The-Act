package core;

import javafx.scene.text.Text;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.layout.VBox;
import static com.almasb.fxgl.dsl.FXGL.*;

public class Hud {
    private final Text hint = new Text(
            "Collect all coins, then reach the exit.");

    public void initUI() {
        Text score = new Text();
        score.setFont(Font.font(22));
        score.setFill(Color.WHITE);
        score.textProperty().bind(getWorldProperties()
                .intProperty("score").asString("Coins: %d"));
        hint.setFill(Color.WHITE);
        VBox hud = new VBox(8, score, hint);
        addUINode(hud, 16, 16);
    }

    public void setStatus(String message) {
        hint.setText(message);
    }
}