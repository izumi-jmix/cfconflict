package ps.izumi.jmix.sample.cfconflict.settings;

import java.util.Collection;

import com.google.common.base.Strings;
import io.jmix.core.common.util.Preconditions;
import io.jmix.ui.component.Component;
import io.jmix.ui.settings.AbstractScreenSettings;
import io.jmix.ui.settings.ComponentSettingsRegistry;
import io.jmix.ui.settings.ScreenSettings;
import io.jmix.ui.settings.ScreenSettingsManager;
import io.jmix.ui.settings.component.ComponentSettings;
import io.jmix.ui.settings.component.SettingsWrapperImpl;
import io.jmix.ui.settings.component.binder.ComponentSettingsBinder;
import io.jmix.ui.settings.component.binder.DataLoadingSettingsBinder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import ps.izumi.jmix.sample.cfconflict.classes.NonNullApi;

import static io.jmix.ui.component.ComponentsHelper.getComponentPath;

@NonNullApi
@Primary
@org.springframework.stereotype.Component
public class ExtScreenSettingsManagerImpl implements ScreenSettingsManager {
    private static final Logger log = LoggerFactory.getLogger(ExtScreenSettingsManagerImpl.class);

    @Autowired
    protected ComponentSettingsRegistry settingsRegistry;

    @Override
    public void applySettings(Collection<Component> components, ScreenSettings screenSettings) {
        Preconditions.checkNotNullArgument(components);
        Preconditions.checkNotNullArgument(screenSettings);

        for (Component component : components) {
            if (Strings.isNullOrEmpty(component.getId())
                    || !settingsRegistry.isSettingsRegisteredFor(component.getClass())) {
                continue;
            }

            log.trace("Applying settings for {} : {} ", getComponentPath(component), component);

            ComponentSettingsBinder binder = settingsRegistry.getSettingsBinder(component.getClass());

            Class<? extends ComponentSettings> settingsClass = settingsRegistry.getSettingsClass(component.getClass());
            ComponentSettings settings = screenSettings.getSettingsOrCreate(getComponentPath(component), settingsClass);

            binder.applySettings(component, new SettingsWrapperImpl(settings));
        }
    }

    @Override
    public void applyDataLoadingSettings(Collection<Component> components, ScreenSettings screenSettings) {
        Preconditions.checkNotNullArgument(components);
        Preconditions.checkNotNullArgument(screenSettings);

        for (Component component : components) {
            if (!settingsRegistry.isSettingsRegisteredFor(component.getClass())
                    || component.getId() == null) {
                continue;
            }

            log.trace("Applying settings for {} : {} ", getComponentPath(component), component);

            Class<? extends ComponentSettings> settingsClass = settingsRegistry.getSettingsClass(component.getClass());

            ComponentSettingsBinder binder = settingsRegistry.getSettingsBinder(component.getClass());

            if (binder instanceof DataLoadingSettingsBinder) {
                ComponentSettings settings = screenSettings.getSettingsOrCreate(getComponentPath(component), settingsClass);
                ((DataLoadingSettingsBinder) binder).applyDataLoadingSettings(component, new SettingsWrapperImpl(settings));
            }
        }
    }

    @Override
    public void saveSettings(Collection<Component> components, ScreenSettings screenSettings) {
        Preconditions.checkNotNullArgument(components);
        Preconditions.checkNotNullArgument(screenSettings);

        boolean isModified = false;

        for (Component component : components) {
            if (!settingsRegistry.isSettingsRegisteredFor(component.getClass())
                    || component.getId() == null) {
                continue;
            }

            log.trace("Saving settings for {} : {}", getComponentPath(component), component);

            Class<? extends ComponentSettings> settingsClass = settingsRegistry.getSettingsClass(component.getClass());

            ComponentSettings settings = screenSettings.getSettingsOrCreate(getComponentPath(component), settingsClass);

            ComponentSettingsBinder binder = settingsRegistry.getSettingsBinder(component.getClass());

            boolean settingsChanged = binder.saveSettings(component, new SettingsWrapperImpl(settings));
            if (settingsChanged) {
                isModified = true;

                screenSettings.put(settings);
            }
        }

        if (isModified || screenSettings.isModified()) {
            if (screenSettings instanceof AbstractScreenSettings) {
                ((AbstractScreenSettings) screenSettings).commit();
            }
        }
    }
}