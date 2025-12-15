package ps.izumi.jmix.sample.cfconflict.facet;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.stream.Collectors;

import io.jmix.ui.component.Component;
import io.jmix.ui.component.Frame;
import io.jmix.ui.component.HasComponents;
import io.jmix.ui.component.HasInnerComponents;
import io.jmix.ui.settings.facet.ScreenSettingsFacet;
import io.jmix.ui.settings.facet.ScreenSettingsFacetImpl;
import io.jmix.ui.settings.facet.ScreenSettingsFacetResolver;
import org.apache.commons.collections4.CollectionUtils;
import ps.izumi.jmix.sample.cfconflict.classes.NonNullApi;

@SuppressWarnings("JmixInternalElementUsage")
@NonNullApi
public class ExtScreenSettingsFacetImpl extends ScreenSettingsFacetImpl implements ScreenSettingsFacet, ScreenSettingsFacetResolver.AfterShowEventHandler {

    @Override
    public Collection<Component> getComponents() {
        checkAttachedFrame();
        assert getOwner() != null;

        Collection<Component> components = Collections.emptyList();

        if (auto) {
            components = getComponents(getOwner());
        } else if (CollectionUtils.isNotEmpty(componentIds)) {
            components = getOwner().getComponents().stream()
                    .filter(component -> componentIds.contains(component.getId()))
                    .collect(Collectors.toList());
        }

        if (CollectionUtils.isNotEmpty(excludedComponentIds)) {
            components = components.stream()
                    .filter(component -> !excludedComponentIds.contains(component.getId()))
                    .collect(Collectors.toList());
        }
        return components;
    }

    private Collection<Component> getComponents(Frame root) {
        final Collection<Component> result = new ArrayList<>();

        final Deque<Component> toIterate = new ArrayDeque<>();
        toIterate.add(root);
        while (!toIterate.isEmpty()) {
            final Component handled = toIterate.pop();
            if (handled instanceof HasComponents asHasComponents) {
                toIterate.addAll(asHasComponents.getOwnComponents());
            }
            if (handled instanceof HasInnerComponents asHasInnerComponents) {
                toIterate.addAll(asHasInnerComponents.getInnerComponents());
            }

            result.add(handled);
        }

        return result;
    }
}
