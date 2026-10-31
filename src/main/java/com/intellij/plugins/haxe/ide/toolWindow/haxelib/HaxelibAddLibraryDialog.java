package com.intellij.plugins.haxe.ide.toolWindow.haxelib;

import consulo.application.ApplicationManager;
import consulo.fileChooser.FileChooserDescriptor;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.project.Project;
import consulo.ui.ex.awt.DialogWrapper;
import consulo.ui.ex.awt.TextFieldWithBrowseButton;
import consulo.ui.ex.awt.ValidationInfo;
import consulo.util.lang.StringUtil;
import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.haxelib.HaxelibGitSpec;
import com.intellij.plugins.haxe.haxelib.HaxelibMetadata;
import com.intellij.plugins.haxe.util.ui.HaxePathFieldChoosers;
import consulo.ui.ex.awt.event.DocumentAdapter;
import consulo.ui.ex.awt.JBRadioButton;
import consulo.ui.ex.awt.JBTextField;
import consulo.ui.ex.awt.JBUI;
import org.jspecify.annotations.Nullable;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Registers a library that is NOT in the haxelib catalog, so the name cannot
 * be picked from a row: the user types it and chooses the source — a local
 * development directory ({@code haxelib dev}) or a git repository to clone
 * ({@code haxelib git}). The layout lives in the matching .form.
 */
final class HaxelibAddLibraryDialog extends DialogWrapper {

  // haxelib's allowed library-name alphabet: letters, digits, '.', '-', '_'
  private static final Pattern LIBRARY_NAME = Pattern.compile("[A-Za-z0-9_.-]+");

  private JPanel panel;
  private JBTextField nameField;
  private JBRadioButton devRadio;
  private TextFieldWithBrowseButton devDirectoryField;
  private JBRadioButton gitRadio;
  private JBTextField gitUrlField;
  private JBTextField gitRefField;

  // the last name auto-filled from a haxelib.json - anything else in the
  // field is the user's own and is never overwritten
  private String autoFilledName = "";
  // the last raw url a name fetch ran for - focus flips must not refetch
  private String fetchedNameUrl = "";

  HaxelibAddLibraryDialog(Project project) {
    super(project);
    setTitle(HaxeBundle.message("haxelib.explorer.add.dialog.title"));

    ButtonGroup methods = new ButtonGroup();
    methods.add(devRadio);
    methods.add(gitRadio);
    devRadio.setSelected(true);
    devRadio.addActionListener(e -> updateMethodEnablement());
    gitRadio.addActionListener(e -> updateMethodEnablement());
    updateMethodEnablement();

    FileChooserDescriptor directories = FileChooserDescriptorFactory.createSingleFolderDescriptor()
      .withTitle(HaxeBundle.messageValue("haxelib.explorer.add.dialog.dev.chooser.title"));
    HaxePathFieldChoosers.browseInto(project, devDirectoryField, directories);

    devDirectoryField.getTextField().getDocument().addDocumentListener(new DocumentAdapter() {
      @Override
      protected void textChanged(DocumentEvent e) {
        fillNameFromDevDirectory();
      }
    });
    FocusAdapter fetchOnFocusLost = new FocusAdapter() {
      @Override
      public void focusLost(FocusEvent e) {
        fillNameFromGitRepository();
      }
    };
    gitUrlField.addFocusListener(fetchOnFocusLost);
    gitRefField.addFocusListener(fetchOnFocusLost);
    init();
  }

  /** Prefills the name discovered in a haxelib.json, never overwriting what the user typed. */
  private void fillName(@Nullable String name) {
    if (name == null || name.isBlank()) return;
    String current = getLibraryName();
    if (current.isEmpty() || current.equals(autoFilledName)) {
      autoFilledName = name.trim();
      nameField.setText(autoFilledName);
    }
  }

  private void fillNameFromDevDirectory() {
    String directory = getDevDirectory();
    if (directory.isEmpty()) return;
    try {
      Path metadata = Path.of(directory).resolve("haxelib.json");
      if (!Files.isRegularFile(metadata)) return;
      fillName(new HaxelibMetadata(Files.readString(metadata)).getName());
    }
    catch (IOException | InvalidPathException e) {
      // no readable haxelib.json - the user names the library themselves
    }
  }

  /** Best-effort: known forges serve raw files over https; elsewhere the user names the library themselves. */
  private void fillNameFromGitRepository() {
    String rawUrl = HaxelibGitSpec.rawHaxelibJsonUrl(getGitUrl(), getGitRef());
    if (rawUrl == null || rawUrl.equals(fetchedNameUrl)) return;
    fetchedNameUrl = rawUrl;
    ApplicationManager.getApplication().executeOnPooledThread(() -> {
      String name = fetchHaxelibJsonName(rawUrl);
      if (name != null) {
        // the dialog is MODAL: without its modality state the fill would
        // only run after it closes
        ApplicationManager.getApplication().invokeLater(() -> fillName(name),
                                                        ApplicationManager.getApplication().getModalityStateForComponent(nameField));
      }
    });
  }

  @Nullable
  private static String fetchHaxelibJsonName(String rawUrl) {
    try {
      // Consulo: plain URLConnection, consulo.http is not a dependency of this module
      URLConnection connection = URI.create(rawUrl).toURL().openConnection();
      connection.setConnectTimeout(3000);
      connection.setReadTimeout(3000);
      String content;
      try (InputStream stream = connection.getInputStream()) {
        content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      }
      return new HaxelibMetadata(content).getName();
    }
    catch (IOException | IllegalArgumentException e) {
      return null;
    }
  }

  private void updateMethodEnablement() {
    devDirectoryField.setEnabled(devRadio.isSelected());
    gitUrlField.setEnabled(gitRadio.isSelected());
    gitRefField.setEnabled(gitRadio.isSelected());
  }

  @Override
  protected JComponent createCenterPanel() {
    panel.setPreferredSize(JBUI.size(480, -1));
    return panel;
  }

  @Override
  public @Nullable JComponent getPreferredFocusedComponent() {
    return nameField;
  }

  @Override
  protected @Nullable ValidationInfo doValidate() {
    String name = getLibraryName();
    if (name.isEmpty()) {
      return new ValidationInfo(HaxeBundle.message("haxelib.explorer.add.dialog.name.required"), nameField);
    }
    if (!LIBRARY_NAME.matcher(name).matches()) {
      return new ValidationInfo(HaxeBundle.message("haxelib.explorer.add.dialog.name.invalid"), nameField);
    }
    if (isDevMethod()) {
      if (!isExistingDirectory(getDevDirectory())) {
        return new ValidationInfo(HaxeBundle.message("haxelib.explorer.add.dialog.dev.required"), devDirectoryField);
      }
    }
    else if (getGitUrl().isEmpty()) {
      return new ValidationInfo(HaxeBundle.message("haxelib.explorer.git.dialog.url.required"), gitUrlField);
    }
    return null;
  }

  private static boolean isExistingDirectory(String text) {
    if (text.isEmpty()) return false;
    try {
      return Files.isDirectory(Path.of(text));
    }
    catch (InvalidPathException e) {
      return false;
    }
  }

  String getLibraryName() {
    return nameField.getText().trim();
  }

  boolean isDevMethod() {
    return devRadio.isSelected();
  }

  String getDevDirectory() {
    return devDirectoryField.getText().trim();
  }

  String getGitUrl() {
    return gitUrlField.getText().trim();
  }

  /** The branch/tag/commit to check out, or null for the repository's default branch. */
  @Nullable
  String getGitRef() {
    return StringUtil.nullize(gitRefField.getText().trim());
  }
}
