package com.homework.plugin.popup.settings;

import com.homework.plugin.service.LocalizationService;
import com.homework.plugin.service.PluginPropertiesService;
import com.homework.plugin.service.SqlSettings;
import com.homework.plugin.task.SqlRun;
import com.homework.plugin.task.SqlServers;
import com.homework.plugin.ui.HtmlSafeText;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.options.ConfigurationException;
import com.intellij.openapi.ui.TextFieldWithBrowseButton;
import com.intellij.ui.TitledSeparator;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.UIUtil;
import javax.swing.JComponent;
import javax.swing.JPanel;

public final class SqlConfigurable implements Configurable {
   private SqlConfigurable.ServerFields own;
   private SqlConfigurable.ServerFields vector;
   private TextFieldWithBrowseButton psql;

   public String getDisplayName() {
      return ((PluginPropertiesService)ApplicationManager.getApplication().getService(PluginPropertiesService.class)).getProperty("product_title")
         + ": PostgreSQL";
   }

   public JComponent createComponent() {
      this.own = new SqlConfigurable.ServerFields(SqlRun.OWN);
      this.vector = new SqlConfigurable.ServerFields(SqlRun.VECTOR);
      JBTextField path = new JBTextField();
      path.getEmptyText().setText(text("sql.settings.psql.auto"));
      this.psql = new TextFieldWithBrowseButton(path);
      this.psql.addBrowseFolderListener(null, FileChooserDescriptorFactory.createSingleFileOrFolderDescriptor());
      JBLabel hint = new JBLabel("<html><div style='width:" + JBUI.scale(400) + "px'>" + HtmlSafeText.escape(text("sql.settings.hint")) + "</div></html>");
      hint.setForeground(UIUtil.getContextHelpForeground());
      FormBuilder form = FormBuilder.createFormBuilder().addComponent(hint);
      section(form, "sql.settings.own", this.own);
      section(form, "sql.settings.vector", this.vector);
      JPanel page = form.addComponent(new TitledSeparator("psql"), 12)
         .addLabeledComponent(text("sql.settings.psql"), this.psql)
         .addComponentFillVertically(new JPanel(), 0)
         .getPanel();
      this.reset();
      return page;
   }

   private static void section(FormBuilder form, String title, SqlConfigurable.ServerFields fields) {
      form.addComponent(new TitledSeparator(text(title)), 12)
         .addLabeledComponent(text("sql.settings.host"), fields.host)
         .addLabeledComponent(text("sql.settings.port"), fields.port)
         .addLabeledComponent(text("sql.settings.user"), fields.user);
   }

   private SqlServers entered() {
      SqlRun.Address first = this.own.address();
      SqlRun.Address second = this.vector.address();
      return first != null && second != null ? new SqlServers(first, second, this.psql.getText().strip()) : null;
   }

   public boolean isModified() {
      return this.own != null && !SqlSettings.read().equals(this.entered());
   }

   public void apply() throws ConfigurationException {
      SqlServers servers = this.entered();
      if (servers == null) {
         throw new ConfigurationException(text("sql.settings.bad.port"));
      }

      if (!servers.psql().isEmpty() && !SqlSettings.findsPsql(servers.psql())) {
         throw new ConfigurationException(String.format(text("sql.settings.bad.psql"), servers.psql()));
      }

      SqlSettings.write(servers);
      this.reset();
   }

   public void reset() {
      if (this.own != null) {
         SqlServers servers = SqlSettings.read();
         this.own.show(servers.own());
         this.vector.show(servers.vector());
         this.psql.setText(servers.psql());
      }
   }

   public void disposeUIResources() {
      this.own = null;
      this.vector = null;
      this.psql = null;
   }

   private static String text(String key) {
      return ((LocalizationService)ApplicationManager.getApplication().getService(LocalizationService.class)).getString(key);
   }

   private static final class ServerFields {
      private final SqlRun.Address byDefault;
      private final JBTextField host;
      private final JBTextField port;
      private final JBTextField user;

      private ServerFields(SqlRun.Address byDefault) {
         this.byDefault = byDefault;
         this.host = field(byDefault.host(), 20);
         this.port = field(String.valueOf(byDefault.port()), 6);
         this.user = field(byDefault.user(), 20);
      }

      private static JBTextField field(String empty, int columns) {
         JBTextField field = new JBTextField(columns);
         field.getEmptyText().setText(empty);
         return field;
      }

      private SqlRun.Address address() {
         return SqlServers.parse(this.host.getText(), this.port.getText(), this.user.getText(), this.byDefault);
      }

      private void show(SqlRun.Address address) {
         this.host.setText(address.host());
         this.port.setText(String.valueOf(address.port()));
         this.user.setText(address.user());
      }
   }
}
