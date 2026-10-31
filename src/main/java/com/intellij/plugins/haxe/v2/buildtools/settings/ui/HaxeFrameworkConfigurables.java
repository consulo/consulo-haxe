package com.intellij.plugins.haxe.v2.buildtools.settings.ui;

import consulo.configurable.SearchableConfigurable;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeFrameworkTargetSettings.Framework;
import org.jspecify.annotations.Nullable;

import javax.swing.JComponent;
import consulo.localize.LocalizeValue;
import consulo.annotation.component.ExtensionImpl;

/**
 * The Settings | Haxe tree: an empty "Haxe" root and "Frameworks" group whose
 * children are the per-framework target tables. Grouping pages carry no UI of
 * their own — the platform renders their children.
 */
public final class HaxeFrameworkConfigurables {

  private HaxeFrameworkConfigurables() {
  }

  private abstract static class GroupPage implements SearchableConfigurable {
    private final String id;
    private final String displayName;

    GroupPage(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
    }

    @Override
    public String getId() {
      return id;
    }

    @Override
    public LocalizeValue getDisplayName() {
      return LocalizeValue.of(displayName);
    }

    @Override
    public @Nullable JComponent createComponent() {
      return null;
    }

    @Override
    public boolean isModified() {
      return false;
    }

    @Override
    public void apply() {
    }
  }

  @ExtensionImpl
  public static final class HaxeRoot extends GroupPage {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public String getId() {
      return "settings.haxe";
    }

    @Override
    public String getParentId() {
      return "editor";
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.settings.root.name");
    }

    public HaxeRoot() {
      super("settings.haxe", HaxeBundle.message("haxe.settings.root.name"));
    }
  }

  @ExtensionImpl
  public static final class Frameworks extends GroupPage {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public String getId() {
      return "settings.haxe.frameworks";
    }

    @Override
    public String getParentId() {
      return "settings.haxe";
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.settings.frameworks.name");
    }

    public Frameworks() {
      super("settings.haxe.frameworks", HaxeBundle.message("haxe.settings.frameworks.name"));
    }
  }

  @ExtensionImpl
  public static final class LimeTargets extends HaxeFrameworkTargetsConfigurable {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public String getId() {
      return "settings.haxe.frameworks.lime";
    }

    @Override
    public String getParentId() {
      return "settings.haxe.frameworks";
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.frameworks.targets.lime");
    }

    public LimeTargets() {
      super(Framework.LIME, "settings.haxe.frameworks.lime", HaxeBundle.message("haxe.frameworks.targets.lime"));
    }
  }

  @ExtensionImpl
  public static final class OpenflTargets extends HaxeFrameworkTargetsConfigurable {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public String getId() {
      return "settings.haxe.frameworks.openfl";
    }

    @Override
    public String getParentId() {
      return "settings.haxe.frameworks";
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.frameworks.targets.openfl");
    }

    public OpenflTargets() {
      super(Framework.OPENFL, "settings.haxe.frameworks.openfl", HaxeBundle.message("haxe.frameworks.targets.openfl"));
    }
  }

  @ExtensionImpl
  public static final class NmeTargets extends HaxeFrameworkTargetsConfigurable {
    // Consulo: registration metadata from upstream plugin.xml
    @Override
    public String getId() {
      return "settings.haxe.frameworks.nme";
    }

    @Override
    public String getParentId() {
      return "settings.haxe.frameworks";
    }

    @Override
    public LocalizeValue getDisplayName() {
      return HaxeBundle.messageValue("haxe.frameworks.targets.nme");
    }

    public NmeTargets() {
      super(Framework.NME, "settings.haxe.frameworks.nme", HaxeBundle.message("haxe.frameworks.targets.nme"));
    }
  }
}
