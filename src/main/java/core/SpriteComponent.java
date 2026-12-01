package core;

import com.almasb.fxgl.entity.component.Component;
import com.almasb.fxgl.texture.AnimationChannel;
import com.almasb.fxgl.texture.AnimatedTexture;
import javafx.util.Duration;
import static com.almasb.fxgl.dsl.FXGL.*;

public class SpriteComponent extends Component {
    private final AnimationChannel idle = new AnimationChannel(
            image("hero_sheet.png"), 4, 32, 32,
            Duration.seconds(1), 0, 0);
    private final AnimationChannel walk = new AnimationChannel(
            image("hero_sheet.png"), 4, 32, 32,
            Duration.seconds(0.4), 1, 3);
    private final AnimatedTexture sprite = new AnimatedTexture(idle);

    @Override
    public void onAdded() {
        entity.getViewComponent().addChild(sprite);
        sprite.loopAnimationChannel(idle);
    }

    public void setMoving(boolean moving) {
        AnimationChannel next = moving ? walk : idle;
        if (sprite.getAnimationChannel() != next)
            sprite.loopAnimationChannel(next);
    }
}