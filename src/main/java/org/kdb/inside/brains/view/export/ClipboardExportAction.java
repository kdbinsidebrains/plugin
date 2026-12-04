package org.kdb.inside.brains.view.export;

import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.util.ui.TextTransferable;
import org.jetbrains.annotations.NotNull;
import org.kdb.inside.brains.settings.KdbSettingsService;
import org.kdb.inside.brains.view.KdbOutputFormatter;

import javax.swing.*;
import java.awt.datatransfer.Transferable;

public final class ClipboardExportAction extends AnExportAction<CopyPasteManager> {
    public ClipboardExportAction(String text, ExportingType type, ExportDataProvider resultView) {
        super(text, type, resultView);
    }

    public ClipboardExportAction(String text, ExportingType type, ExportDataProvider resultView, String description) {
        super(text, type, resultView, description);
    }

    public ClipboardExportAction(String text, ExportingType type, ExportDataProvider resultView, String description, Icon icon) {
        super(text, type, resultView, description, icon);
    }

    @Override
    protected CopyPasteManager getExportConfig(Project project, ExportDataProvider view) {
        return CopyPasteManager.getInstance();
    }

    @Override
    protected void exportResultView(Project project, ExportingType type, CopyPasteManager copyPasteManager, ExportDataProvider dataProvider, @NotNull ProgressIndicator indicator) {
        final JTable table = dataProvider.getTable();

        final StringBuilder htmlStr = new StringBuilder();
        final StringBuilder plainStr = new StringBuilder();

        final ExportingType.IndexIterator ri = type.rowsIterator(table);
        final ExportingType.IndexIterator ci = type.columnsIterator(table);

        final boolean showGrid = KdbSettingsService.getInstance().getTableOptions().isShowGrid();
        htmlStr.append("<html>\n<body>\n<table style=\"border-collapse: collapse;");
        if (showGrid) {
            htmlStr.append(" border: 1px solid #808080;");
        }
        htmlStr.append("\">\n");

        if (type.withHeader()) {
            htmlStr.append("<tr>\n");

            for (int i = ci.reset(); i != -1; i = ci.next()) {
                String val = table.getColumnName(i);
                plainStr.append(val).append('\t');
                htmlStr.append("  <th style=\"background-color: #F5F5F5; padding-left: 8px; padding-right: 8px;");
                if (showGrid) {
                    htmlStr.append(" border: 1px solid #808080;");
                }
                htmlStr.append("\">").append(StringUtil.escapeXmlEntities(val)).append("</th>\n");
            }
            // we want a newline at the end of each line and not a tab
            plainStr.deleteCharAt(plainStr.length() - 1).append('\n');
            htmlStr.append("</tr>\n");
        }

        int count = 0;
        double totalCount = ri.count() * ci.count();
        indicator.setIndeterminate(false);
        final KdbOutputFormatter formatter = dataProvider.getOutputFormatter();
        for (int r = ri.reset(); r != -1 && !indicator.isCanceled(); r = ri.next()) {
            htmlStr.append("<tr>\n");
            for (int c = ci.reset(); c != -1 && !indicator.isCanceled(); c = ci.next()) {
                Object obj = table.getValueAt(r, c);
                String val = formatter.objectToString(obj);
                plainStr.append(val).append('\t');

                htmlStr.append("  <td style=\"").append(getCellStyle(r, showGrid)).append("\">");
                htmlStr.append(StringUtil.escapeXmlEntities(val));
                htmlStr.append("</td>\n");
                indicator.setFraction(count++ / totalCount);
            }
            // we want a newline at the end of each line and not a tab
            plainStr.deleteCharAt(plainStr.length() - 1).append('\n');
            htmlStr.append("</tr>\n");
        }

        if (indicator.isCanceled()) {
            return;
        }

        // remove the last newline
        plainStr.deleteCharAt(plainStr.length() - 1);
        htmlStr.append("</table>\n</body>\n</html>");

        final Transferable transferable = new TextTransferable(
                htmlStr.toString(),
                plainStr.toString()
        );
        copyPasteManager.setContents(transferable);
    }

    private String getCellStyle(int row, boolean showGrid) {
        final StringBuilder style = new StringBuilder("padding-left: 8px; padding-right: 8px;");
        if (row % 2 != 0) {
            style.append("background-color: #F8F9FA;");
        }
        if (showGrid) {
            style.append(" border: 1px solid #808080;");
        }
        return style.toString();
    }
}