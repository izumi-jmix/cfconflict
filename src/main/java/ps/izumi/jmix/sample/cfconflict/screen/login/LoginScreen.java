package ps.izumi.jmix.sample.cfconflict.screen.login;

import dev.codesoapbox.dummy4j.Dummy4j;
import io.jmix.core.MessageTools;
import io.jmix.core.Messages;
import io.jmix.core.SaveContext;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.security.SystemAuthenticator;
import io.jmix.securityui.authentication.AuthDetails;
import io.jmix.securityui.authentication.LoginScreenSupport;
import io.jmix.ui.JmixApp;
import io.jmix.ui.Notifications;
import io.jmix.ui.action.Action;
import io.jmix.ui.component.*;
import io.jmix.ui.navigation.Route;
import io.jmix.ui.screen.*;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import ps.izumi.jmix.sample.cfconflict.entity.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

@UiController("LoginScreen")
@UiDescriptor("login-screen.xml")
@Route(path = "login", root = true)
public class LoginScreen extends Screen {

    @Autowired
    private TextField<String> usernameField;

    @Autowired
    private PasswordField passwordField;

    @Autowired
    private CheckBox rememberMeCheckBox;

    @Autowired
    private ComboBox<Locale> localesField;

    @Autowired
    private Notifications notifications;

    @Autowired
    private Messages messages;

    @Autowired
    private MessageTools messageTools;

    @Autowired
    private LoginScreenSupport loginScreenSupport;

    @Autowired
    private JmixApp app;

    @Value("${ui.login.defaultUsername:}")
    private String defaultUsername;

    @Value("${ui.login.defaultPassword:}")
    private String defaultPassword;

    @Autowired
    private SystemAuthenticator authenticator;
    @Autowired
    private UnconstrainedDataManager dataManager;

    private final Logger log = LoggerFactory.getLogger(LoginScreen.class);

    @Subscribe
    private void onAfterShow(final AfterShowEvent event) {
        login();

        final var users = dataManager.load(User.class)
                .all()
                .fetchPlan(b -> b.add("id").partial(true))
                .list();
        if (users.size() >= 1000) {
            return;
        } else {
            final var dummy4j = new Dummy4j();
            final var nameDummy = dummy4j.name();

            final Map<String, Integer> usedUsernames = new HashMap<>();
            final List<User> created = new ArrayList<>(1000);
            for (int i = 0; i < 1000; i++) {
                final var firstName = nameDummy.firstName();
                final var lastName = nameDummy.lastName();
                final var rawUsername = String.format("%s_%s",
                        lastName.toLowerCase(),
                        either(firstName, "?", s -> !s.isEmpty())
                                .toLowerCase()
                                .charAt(0)
                );
                final String username;
                if (usedUsernames.containsKey(rawUsername)) {
                    final var count = either(usedUsernames.get(rawUsername), 1, Objects::nonNull) + 1;
                    username = rawUsername + count;
                    usedUsernames.put(rawUsername, count);
                } else {
                    username = rawUsername;
                    usedUsernames.put(rawUsername, 1);
                }

                final var user = dataManager.create(User.class);
                user.setUsername(username);
                user.setPassword("${noop}" + user.getUsername());
                user.setFirstName(firstName);
                user.setLastName(lastName);
                created.add(user);
            }

            for (int i = 0; i < 1000; i++) {
                final var isEven = i % 2 == 0;
                created.get(i).setActive(isEven);
            }

            dataManager.save(new SaveContext()
                    .saving(created)
                    .setDiscardSaved(true)
            );
        }
    }

    private <T> T either(T s, T another, Predicate<T> requiredCondition) {
        if (requiredCondition.test(s)) {
            return s;
        } else {
            return another;
        }
    }

    @Subscribe
    private void onInit(InitEvent event) {
        usernameField.focus();
        initLocalesField();
        initDefaultCredentials();
    }

    private void initLocalesField() {
        localesField.setOptionsMap(messageTools.getAvailableLocalesMap());
        localesField.setValue(app.getLocale());
        localesField.addValueChangeListener(this::onLocalesFieldValueChangeEvent);
    }

    private void onLocalesFieldValueChangeEvent(HasValue.ValueChangeEvent<Locale> event) {
        //noinspection ConstantConditions
        app.setLocale(event.getValue());
        UiControllerUtils.getScreenContext(this).getScreens()
                .create(this.getClass(), OpenMode.ROOT)
                .show();
    }

    private void initDefaultCredentials() {
        if (StringUtils.isNotBlank(defaultUsername)) {
            usernameField.setValue(defaultUsername);
        } else {
            usernameField.setValue("");
        }

        if (StringUtils.isNotBlank(defaultPassword)) {
            passwordField.setValue(defaultPassword);
        } else {
            passwordField.setValue("");
        }
    }

    @Subscribe("submit")
    private void onSubmitActionPerformed(Action.ActionPerformedEvent event) {
        login();
    }

    private void login() {
        String username = usernameField.getValue();
        String password = passwordField.getValue();

        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password)) {
            notifications.create(Notifications.NotificationType.WARNING)
                    .withCaption(messages.getMessage(getClass(), "emptyUsernameOrPassword"))
                    .show();
            return;
        }

        try {
            loginScreenSupport.authenticate(
                    AuthDetails.of(username, password)
                            .withLocale(localesField.getValue())
                            .withRememberMe(rememberMeCheckBox.isChecked()), this);
        } catch (BadCredentialsException | DisabledException | LockedException e) {
            log.warn("Login failed for user '{}': {}", username, e.toString());
            notifications.create(Notifications.NotificationType.ERROR)
                    .withCaption(messages.getMessage(getClass(), "loginFailed"))
                    .withDescription(messages.getMessage(getClass(), "badCredentials"))
                    .show();
        }
    }
}
