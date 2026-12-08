package com.automationedge.ps.plugins.pinae;

import com.automationedge.ps.core.exception.ProcessStudioException;
import com.automationedge.ps.core.extension.ExtensionPoint;
import com.automationedge.ps.core.extension.ExtensionPointInterface;
import com.automationedge.ps.core.logging.LogChannelInterface;
import com.automationedge.ps.ui.studio.workflow.StepMenuExtension;
import com.automationedge.ps.ui.studio.workflow.WorkflowGraph;
import com.automationedge.ps.workflow.step.StepMeta;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.pentaho.ui.xul.containers.XulMenupopup;

/**
 * Adds a "PinAE: Fixar Preview em Data Grid" action to the step right-click menu.
 */
@ExtensionPoint(
    id = "PinAEStepContextMenu",
    extensionPointId = "WorkflowStepRightClick",
    description = "Adds a PinAE context menu item on workflow steps to pin preview data into a Data Grid step"
)
public class PinAEStepContextMenuExtension implements ExtensionPointInterface {

    private static final String SEPARATOR_ID = "pinae.step.separator";
    private static final String ACTION_ID = "pinae.step.context";

    @Override
    public void callExtensionPoint(LogChannelInterface log, Object object) throws ProcessStudioException {
        try {
            if (!(object instanceof StepMenuExtension)) {
                return;
            }
            StepMenuExtension ext = (StepMenuExtension) object;
            WorkflowGraph wg = ext.getWorkflowGraph();
            XulMenupopup popup = ext.getMenu();
            if (wg == null || popup == null) {
                return;
            }
            Object managed = popup.getManagedObject();
            if (!(managed instanceof IMenuManager)) {
                return;
            }
            IMenuManager menuManager = (IMenuManager) managed;
            StepMeta currentStep = wg.getCurrentStep();
            if (currentStep == null) {
                return;
            }

            IContributionItem oldAction = menuManager.find(ACTION_ID);
            if (oldAction != null) {
                menuManager.remove(oldAction);
            }
            IContributionItem oldSep = menuManager.find(SEPARATOR_ID);
            if (oldSep != null) {
                menuManager.remove(oldSep);
            }

            PinAEService.PreviewSnapshot snapshot = PinAEService.findPreviewSnapshot(wg, currentStep);
            boolean hasData = snapshot != null && snapshot.rowMeta != null && snapshot.rowMeta.size() > 0;
            int rowCount = (hasData && snapshot.rows != null) ? snapshot.rows.size() : 0;
            String label = hasData
                ? "\uD83D\uDCCC PinAE: Fixar Preview em Data Grid (" + rowCount + " linhas)"
                : "\uD83D\uDCCC PinAE: Fixar Preview em Data Grid (sem preview)";

            Separator sep = new Separator(SEPARATOR_ID);
            menuManager.add(sep);

            Action action = new Action(label) {
                @Override
                public void run() {
                    PinAEService.pinStepFromPreview(wg, currentStep);
                }
            };
            action.setId(ACTION_ID);
            action.setEnabled(hasData);
            menuManager.add(new ActionContributionItem(action));
        } catch (Throwable t) {
            if (log != null) {
                log.logError("PinAEStepContextMenuExtension failed", t);
            }
        }
    }
}
