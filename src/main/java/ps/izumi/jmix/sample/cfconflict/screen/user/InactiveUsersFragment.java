package ps.izumi.jmix.sample.cfconflict.screen.user;

import io.jmix.ui.screen.Screen;
import io.jmix.ui.screen.ScreenFragment;
import io.jmix.ui.screen.Subscribe;
import io.jmix.ui.screen.Target;
import io.jmix.ui.screen.UiController;
import io.jmix.ui.screen.UiDescriptor;

@UiController("InactiveUsersFragment")
@UiDescriptor("inactive-users-fragment.xml")
public class InactiveUsersFragment extends ScreenFragment {

    @Subscribe(target = Target.PARENT_CONTROLLER)
    public void onBeforeShow(final Screen.BeforeShowEvent event) {
        final var screenData = getScreenData();
        final var loadersIds = screenData.getLoaderIds();
        for (final var loaderId : loadersIds) {
            final var loader = screenData.getLoader(loaderId);
            loader.load();
        }
    }
}