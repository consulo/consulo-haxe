package com.intellij.plugins.haxe.ide.formatter.settings;

import consulo.language.codeStyle.ui.setting.CodeStyleAbstractPanel;
import consulo.colorScheme.EditorColorsScheme;
import consulo.codeEditor.EditorHighlighter;
import consulo.language.editor.highlight.EditorHighlighterFactory;
import consulo.virtualFileSystem.fileType.FileType;
import consulo.configurable.ConfigurationException;
import com.intellij.plugins.haxe.HaxeFileType;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.ui.ex.awt.event.DocumentAdapter;
import consulo.ui.ex.awt.JBUI;
import org.jspecify.annotations.Nullable;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;

/**
 * Base for the Haxe code style tabs: an options form on the left, the shared
 * preview editor on the right (absent when the tab has no preview text).
 * A subclass builds its form in its constructor, hands it to
 * {@link #initPanel} and {@link #watch}es its widgets, so every edit reaches
 * {@link #previewChanged} and the preview reformats from the edited values
 * immediately.
 */
public abstract class HaxeOptionsPreviewPanelBase extends CodeStyleAbstractPanel {

  private JPanel panel;

  protected HaxeOptionsPreviewPanelBase(CodeStyleSettings settings) {
    super(settings);
  }

  protected static HaxeCodeStyleSettings haxeSettings(CodeStyleSettings settings) {
    return settings.getCustomSettings(HaxeCodeStyleSettings.class);
  }

  /** Lays the options form out beside the preview editor. Call once, after the form's fields exist. */
  protected final void initPanel(JPanel form) {
    form.setBorder(JBUI.Borders.empty(10));
    JPanel options = new JPanel(new BorderLayout());
    options.add(form, BorderLayout.NORTH);
    panel = new JPanel(new BorderLayout());
    panel.add(options, BorderLayout.WEST);
    if (getEditor() != null) {
      panel.add(getEditor().getComponent(), BorderLayout.CENTER);
    }
  }

  /** A toggle whose every click reformats the preview. */
  protected final void watch(AbstractButton button) {
    button.addActionListener(event -> previewChanged());
  }

  /** A text field whose every keystroke reformats the preview. */
  protected final void watch(JTextComponent field) {
    field.getDocument().addDocumentListener(new DocumentAdapter() {
      @Override
      protected void textChanged(DocumentEvent event) {
        previewChanged();
      }
    });
  }

  /** Pushes the form's values into the panel's settings copy, which the preview reformats from. */
  protected final void previewChanged() {
    try {
      apply(getSettings());
    }
    catch (ConfigurationException ignored) {
      // a mid-edit value may not validate; the preview keeps the last good state
    }
    somethingChanged();
  }

  @Override
  public @Nullable JComponent getPanel() {
    return panel;
  }

  @Override
  protected int getRightMargin() {
    return 60;
  }

  @Override
  protected @Nullable EditorHighlighter createHighlighter(EditorColorsScheme scheme) {
    return EditorHighlighterFactory.getInstance().createEditorHighlighter(getFileType(), scheme, null);
  }

  @Override
  protected FileType getFileType() {
    return HaxeFileType.INSTANCE;
  }
}
