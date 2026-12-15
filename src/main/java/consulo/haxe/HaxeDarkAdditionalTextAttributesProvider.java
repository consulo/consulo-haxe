package consulo.haxe;

import com.intellij.plugins.haxe.ide.highlight.HaxeSyntaxHighlighterColors;
import consulo.annotation.component.ExtensionImpl;
import consulo.colorScheme.AttributesFlyweightBuilder;
import consulo.colorScheme.EditorColorSchemeExtender;
import consulo.colorScheme.EditorColorsScheme;
import consulo.ui.color.RGBColor;
import jakarta.annotation.Nonnull;

/**
 * @author VISTALL
 * @since 20-Aug-22
 */
@ExtensionImpl
public class HaxeDarkAdditionalTextAttributesProvider implements EditorColorSchemeExtender {
    @Override
    public void extend(Builder builder) {
        builder.add(HaxeSyntaxHighlighterColors.CONDITIONALLY_NOT_COMPILED, AttributesFlyweightBuilder.create()
            .withForeground(new RGBColor(0x89, 0xB2, 0x70))
            .build());

        builder.add(HaxeSyntaxHighlighterColors.DEFINED_VAR, AttributesFlyweightBuilder.create()
            .withForeground(new RGBColor(0x57, 0xAF, 0x20))
            .withBoldFont()
            .build());

        builder.add(HaxeSyntaxHighlighterColors.UNDEFINED_VAR, AttributesFlyweightBuilder.create()
            .withForeground(new RGBColor(0x61, 0x7F, 0x50))
            .build());
    }

    @Nonnull
    @Override
    public String getColorSchemeId() {
        return EditorColorsScheme.DARCULA_SCHEME_NAME;
    }
}
