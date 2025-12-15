package ps.izumi.jmix.sample.cfconflict.facet;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.google.common.base.Strings;
import io.jmix.ui.GuiDevelopmentException;
import io.jmix.ui.xml.FacetProvider;
import io.jmix.ui.xml.layout.ComponentLoader;
import org.dom4j.Element;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import ps.izumi.jmix.sample.cfconflict.classes.NonNullApi;

@NonNullApi
@Primary
@Component
public class ExtScreenSettingsFacetProvider implements FacetProvider<ExtScreenSettingsFacetImpl> {

    @Override
    public Class<ExtScreenSettingsFacetImpl> getFacetClass() {
        return ExtScreenSettingsFacetImpl.class;
    }

    @Override
    public ExtScreenSettingsFacetImpl create() {
        return new ExtScreenSettingsFacetImpl();
    }

    @Override
    public String getFacetTag() {
        return "screenSettings";
    }

    @Override
    public void loadFromXml(ExtScreenSettingsFacetImpl facet, Element element, ComponentLoader.ComponentContext context) {
        loadId(element).ifPresent(facet::setId);

        loadAuto(element).ifPresent(facet::setAuto);

        Map<String, Boolean> components = loadComponents(context, element);

        List<String> excludedIds = filterExcludedIds(components);
        facet.excludeComponentIds(excludedIds.toArray(new String[0]));

        if (!facet.isAuto()) {
            List<String> ids = filterIncludedIds(components);
            facet.addComponentIds(ids.toArray(new String[0]));
        }
    }

    protected Optional<String> loadId(Element element) {
        String id = element.attributeValue("id");

        return Optional.ofNullable(id);
    }

    protected Optional<Boolean> loadAuto(Element element) {
        String auto = element.attributeValue("auto");
        if (!Strings.isNullOrEmpty(auto)) {
            return Optional.of(Boolean.parseBoolean(auto));
        }

        return Optional.empty();
    }

    protected List<String> filterIncludedIds(Map<String, Boolean> components) {
        return components.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    protected List<String> filterExcludedIds(Map<String, Boolean> components) {
        return components.entrySet().stream()
                .filter(entry -> !entry.getValue())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    protected Map<String, Boolean> loadComponents(ComponentLoader.ComponentContext context, Element root) {
        Element componentsElement = root.element("components");
        if (componentsElement == null) {
            return Collections.emptyMap();
        }

        List<Element> components = componentsElement.elements("component");
        Map<String, Boolean> result = new HashMap<>(components.size());

        for (Element element : components) {
            String id = element.attributeValue("id");
            if (id == null) {
                throw new GuiDevelopmentException("ScreenSettings component does not define an id", context);
            }
            String enabled = element.attributeValue("enabled");
            result.put(id, Strings.isNullOrEmpty(enabled) || Boolean.parseBoolean(enabled));
        }

        return result;
    }
}
