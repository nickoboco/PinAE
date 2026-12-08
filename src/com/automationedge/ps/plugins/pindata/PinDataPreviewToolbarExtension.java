package com.automationedge.ps.plugins.pindata;

import com.automationedge.ps.core.exception.ProcessStudioException;
import com.automationedge.ps.core.extension.ExtensionPoint;
import com.automationedge.ps.core.extension.ExtensionPointInterface;
import com.automationedge.ps.core.logging.LogChannelInterface;
import com.automationedge.ps.ui.studio.ProcessStudio;
import com.automationedge.ps.ui.studio.workflow.WorkflowGraph;
import com.automationedge.ps.ui.studio.workflow.WorkflowPreviewExtension;
import com.automationedge.ps.workflow.step.StepMeta;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

/**
 * Adds a "Pin -> Data Grid" button to the bottom Preview Data toolbar.
 */
@ExtensionPoint(
    id = "PinDataPreviewToolbar",
    extensionPointId = "WorkflowPreviewCreated",
    description = "Adds a Pin -> Data Grid button to the Workflow Preview Data toolbar"
)
public class PinDataPreviewToolbarExtension implements ExtensionPointInterface {

    private static final String ITEM_KEY = "ae.pindata.toolbar.item";

    @Override
    public void callExtensionPoint(LogChannelInterface log, Object object) throws ProcessStudioException {
        if (!(object instanceof WorkflowPreviewExtension)) {
            return;
        }
        WorkflowPreviewExtension ext = (WorkflowPreviewExtension) object;
        Control toolbarControl = ext.getPreviewToolbar();
        if (!(toolbarControl instanceof ToolBar) || toolbarControl.isDisposed()) {
            return;
        }
        ToolBar toolBar = (ToolBar) toolbarControl;
        if (toolBar.getData(ITEM_KEY) != null) {
            return;
        }

        new ToolItem(toolBar, SWT.SEPARATOR);
        ToolItem pinItem = new ToolItem(toolBar, SWT.PUSH);
        pinItem.setText("Pin \u2192 Data Grid");
        pinItem.setToolTipText("Fixar os dados do Preview atual em um novo step Data Grid");
        pinItem.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
                ProcessStudio ps = ProcessStudio.getInstance();
                WorkflowGraph wg = ps != null ? ps.getActiveWorkflowGraph() : null;
                if (wg == null || wg.workflowPreviewDelegate == null) {
                    return;
                }
                StepMeta selected = wg.workflowPreviewDelegate.getSelectedStep();
                PinDataService.pinStepFromPreview(wg, selected);
            }
        });

        toolBar.setData(ITEM_KEY, pinItem);
        toolBar.pack();
        if (ext.getPreviewTab() != null && !ext.getPreviewTab().isDisposed()) {
            ext.getPreviewTab().layout(true, true);
        }
    }
}
