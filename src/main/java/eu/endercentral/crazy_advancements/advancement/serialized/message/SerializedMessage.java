package eu.endercentral.crazy_advancements.advancement.serialized.message;


import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent.Action;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public record SerializedMessage(String text, String selector, String keybind, String color, boolean bold,
    boolean italic, boolean underlined, HoverEvent hoverEvent, ClickEvent clickEvent, List<SerializedMessage> extra) {


    public Component deserial() {
        Component message = Component.empty();
        if (text() != null && !text().isEmpty()) {
            message = Component.text(text());
        } else if (selector() != null && !selector().isEmpty()) {
            message = Component.selector(selector());
        } else if (keybind() != null && !keybind().isEmpty()) {
            message = Component.keybind(keybind());
        }

        if (color() != null && !color().isEmpty()) {
            message = message.color(NamedTextColor.NAMES.valueOr(color().toLowerCase(), NamedTextColor.WHITE));
        }

        if (bold()) message = message.decoration(TextDecoration.BOLD, TextDecoration.State.TRUE);
        if (italic()) message = message.decoration(TextDecoration.ITALIC, TextDecoration.State.TRUE);
        if (underlined()) message = message.decoration(TextDecoration.UNDERLINED, TextDecoration.State.TRUE);

        if (hoverEvent() != null) {
            message = message.hoverEvent(net.kyori.adventure.text.event.HoverEvent.hoverEvent(net.kyori.adventure.text.event.HoverEvent.Action
                .SHOW_TEXT, Component.text(hoverEvent().getContents())));
        }

        if (clickEvent() != null) {
            switch (Action.NAMES.value(clickEvent().getAction().toUpperCase(Locale.ROOT))) {
                case final Action.OpenUrl ignored -> net.kyori.adventure.text.event.ClickEvent.openUrl(clickEvent().getValue());
                case final Action.OpenFile ignored -> net.kyori.adventure.text.event.ClickEvent.openFile(clickEvent().getValue());
                case final Action.RunCommand ignored -> net.kyori.adventure.text.event.ClickEvent.runCommand(clickEvent().getValue());
                case final Action.SuggestCommand ignored -> net.kyori.adventure.text.event.ClickEvent.suggestCommand(clickEvent().getValue());
                case final Action.CopyToClipboard ignored -> net.kyori.adventure.text.event.ClickEvent.copyToClipboard(clickEvent().getValue());
                default -> {}
            }
        }

        if (extra() != null) {
            message = message.children(extra().stream().map(sm -> sm.deserial()).toList());
        }

        return message;
    }

}