package com.automationedge.ps.plugins.pindata;

import com.automationedge.ps.core.gui.UndoInterface;
import com.automationedge.ps.core.logging.LogChannel;
import com.automationedge.ps.core.logging.LogChannelInterface;
import com.automationedge.ps.core.plugins.PluginInterface;
import com.automationedge.ps.core.plugins.PluginRegistry;
import com.automationedge.ps.core.plugins.StepPluginType;
import com.automationedge.ps.core.row.RowMetaInterface;
import com.automationedge.ps.core.row.ValueMetaInterface;
import com.automationedge.ps.ui.studio.ProcessStudio;
import com.automationedge.ps.ui.studio.workflow.WorkflowGraph;
import com.automationedge.ps.ui.studio.workflow.WorkflowPreviewDelegate;
import com.automationedge.ps.workflow.WorkflowMeta;
import com.automationedge.ps.workflow.debug.StepDebugMeta;
import com.automationedge.ps.workflow.debug.WorkflowDebugMeta;
import com.automationedge.ps.workflow.step.StepMeta;
import com.automationedge.ps.workflow.step.StepMetaInterface;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;

/**
 * Resolves captured preview rows for a step and creates a pre-populated Data Grid step on the canvas.
 */
public final class PinDataService {

    private static final LogChannelInterface LOG = new LogChannel("AE-PinData");
    private static final String DATA_GRID_STEP_ID = "DataGrid";

    private PinDataService() {
    }

    public static final class PreviewSnapshot {
        public final StepMeta sourceStep;
        public final RowMetaInterface rowMeta;
        public final List<Object[]> rows;

        public PreviewSnapshot(StepMeta sourceStep, RowMetaInterface rowMeta, List<Object[]> rows) {
            this.sourceStep = sourceStep;
            this.rowMeta = rowMeta;
            this.rows = rows;
        }
    }

    /**
     * Looks up preview metadata and rows for {@code stepMeta} from the active Preview tab first,
     * then falls back to {@code WorkflowGraph.getLastWorkflowDebugMeta()}.
     */
    @SuppressWarnings("unchecked")
    public static PreviewSnapshot findPreviewSnapshot(WorkflowGraph wg, StepMeta stepMeta) {
        if (wg == null || stepMeta == null) {
            return null;
        }

        WorkflowPreviewDelegate previewDelegate = wg.workflowPreviewDelegate;
        if (previewDelegate != null) {
            Map<StepMeta, List<Object[]>> dataMap = previewDelegate.getPreviewDataMap();
            Map<StepMeta, RowMetaInterface> metaMap = getPreviewMetaMap(previewDelegate);
            if (metaMap != null && dataMap != null) {
                RowMetaInterface rowMeta = metaMap.get(stepMeta);
                List<Object[]> rows = dataMap.get(stepMeta);
                if (rowMeta != null && rows != null) {
                    return new PreviewSnapshot(stepMeta, rowMeta, rows);
                }
            }
        }

        WorkflowDebugMeta debugMeta = wg.getLastWorkflowDebugMeta();
        if (debugMeta != null && debugMeta.getStepDebugMetaMap() != null) {
            StepDebugMeta stepDebugMeta = debugMeta.getStepDebugMetaMap().get(stepMeta);
            if (stepDebugMeta != null && stepDebugMeta.getRowBufferMeta() != null && stepDebugMeta.getRowBuffer() != null) {
                return new PreviewSnapshot(stepMeta, stepDebugMeta.getRowBufferMeta(), stepDebugMeta.getRowBuffer());
            }
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private static Map<StepMeta, RowMetaInterface> getPreviewMetaMap(WorkflowPreviewDelegate delegate) {
        try {
            Field f = WorkflowPreviewDelegate.class.getDeclaredField("previewMetaMap");
            f.setAccessible(true);
            return (Map<StepMeta, RowMetaInterface>) f.get(delegate);
        } catch (Exception e) {
            LOG.logError("Unable to read previewMetaMap from WorkflowPreviewDelegate", e);
            return null;
        }
    }

    /**
     * Creates a new Data Grid step populated with the preview schema and rows of {@code stepMeta},
     * placing it near the source step without altering existing hops.
     */
    public static void pinStepFromPreview(WorkflowGraph wg, StepMeta stepMeta) {
        if (wg == null) {
            return;
        }
        Shell shell = wg.getShell();
        if (stepMeta == null) {
            showInfo(shell, "Pin Data", "Selecione um step com dados no Preview primeiro.");
            return;
        }

        PreviewSnapshot snapshot = findPreviewSnapshot(wg, stepMeta);
        if (snapshot == null || snapshot.rowMeta == null || snapshot.rowMeta.size() == 0) {
            showInfo(shell, "Pin Data",
                "Nenhum dado de Preview encontrado para o step \"" + stepMeta.getName() + "\".\n\n"
                + "Execute ou faça Preview do workflow com o modo Preview ativo (First/Last) primeiro.");
            return;
        }

        try {
            WorkflowMeta workflowMeta = wg.getWorkflowMeta();
            ProcessStudio ps = ProcessStudio.getInstance();
            if (workflowMeta == null || ps == null) {
                return;
            }

            PluginRegistry registry = PluginRegistry.getInstance();
            StepMetaInterface dataGridMeta = createPopulatedDataGridMeta(snapshot.rowMeta, snapshot.rows);
            if (dataGridMeta == null) {
                showError(shell, "Pin Data", "Step DataGrid não encontrado no PluginRegistry.");
                return;
            }
            PluginInterface dataGridPlugin = registry.findPluginWithId(StepPluginType.class, DATA_GRID_STEP_ID);

            String newName = buildUniqueStepName(workflowMeta, "Pinned - " + stepMeta.getName());
            StepMeta newStep = new StepMeta(dataGridPlugin.getIds()[0], newName, dataGridMeta);

            com.automationedge.ps.core.gui.Point srcLoc = stepMeta.getLocation();
            int baseX = srcLoc != null ? srcLoc.x : 100;
            int baseY = srcLoc != null ? srcLoc.y + 110 : 100;
            com.automationedge.ps.core.gui.Point freeLoc = findNonOverlappingLocation(workflowMeta, baseX, baseY);
            newStep.setLocation(freeLoc.x, freeLoc.y);
            newStep.setDraw(true);

            workflowMeta.unselectAll();
            newStep.setSelected(true);
            workflowMeta.addStep(newStep);
            ps.addUndoNew((UndoInterface) workflowMeta, new StepMeta[] { newStep },
                new int[] { workflowMeta.indexOfStep(newStep) });
            ps.refreshTree();
            ps.setShellText();
            wg.redraw();
        } catch (Exception e) {
            LOG.logError("Failed to create pinned Data Grid step", e);
            showError(shell, "Pin Data - Erro", "Falha ao criar Data Grid: " + e.getMessage());
        }
    }

    public static StepMetaInterface createPopulatedDataGridMeta(RowMetaInterface rowMeta, List<Object[]> rows)
            throws Exception {
        PluginRegistry registry = PluginRegistry.getInstance();
        PluginInterface dataGridPlugin = registry.findPluginWithId(StepPluginType.class, DATA_GRID_STEP_ID);
        if (dataGridPlugin == null) {
            return null;
        }
        StepMetaInterface dataGridMeta = (StepMetaInterface) registry.loadClass(dataGridPlugin);
        dataGridMeta.setDefault();
        populateDataGridMeta(dataGridMeta, rowMeta, rows);
        return dataGridMeta;
    }

    private static void populateDataGridMeta(StepMetaInterface dataGridMeta, RowMetaInterface rowMeta, List<Object[]> rows)
            throws Exception {
        int nrFields = rowMeta.size();
        invoke(dataGridMeta, "allocate", new Class<?>[] { int.class }, nrFields);

        String[] fieldName = new String[nrFields];
        String[] fieldType = new String[nrFields];
        String[] fieldFormat = new String[nrFields];
        int[] fieldLength = new int[nrFields];
        int[] fieldPrecision = new int[nrFields];
        String[] currency = new String[nrFields];
        String[] decimal = new String[nrFields];
        String[] group = new String[nrFields];
        boolean[] setEmptyString = new boolean[nrFields];
        boolean[] secret = new boolean[nrFields];

        ValueMetaInterface[] effectiveMetas = new ValueMetaInterface[nrFields];

        for (int i = 0; i < nrFields; i++) {
            ValueMetaInterface raw = rowMeta.getValueMeta(i);
            ValueMetaInterface eff = (raw.isStorageBinaryString() && raw.getStorageMetadata() != null)
                ? raw.getStorageMetadata()
                : raw;
            effectiveMetas[i] = eff;

            fieldName[i] = raw.getName();
            fieldType[i] = resolveDataGridTypeName(eff);
            int type = eff.getType();
            if (type == ValueMetaInterface.TYPE_NUMBER || type == ValueMetaInterface.TYPE_BIGNUMBER) {
                fieldFormat[i] = "0.################;-0.################";
                decimal[i] = ".";
                group[i] = "";
                currency[i] = "";
            } else if (type == ValueMetaInterface.TYPE_INTEGER) {
                fieldFormat[i] = "0;-0";
                decimal[i] = ".";
                group[i] = "";
                currency[i] = "";
            } else if (type == ValueMetaInterface.TYPE_DATE) {
                fieldFormat[i] = "yyyy-MM-dd HH:mm:ss.SSS";
                decimal[i] = "";
                group[i] = "";
                currency[i] = "";
            } else {
                fieldFormat[i] = nonNull(eff.getConversionMask());
                currency[i] = nonNull(eff.getCurrencySymbol());
                decimal[i] = nonNull(eff.getDecimalSymbol());
                group[i] = nonNull(eff.getGroupingSymbol());
            }
            fieldLength[i] = eff.getLength();
            fieldPrecision[i] = eff.getPrecision();
            setEmptyString[i] = false;
            secret[i] = raw.isSecret();
        }

        invoke(dataGridMeta, "setFieldName", new Class<?>[] { String[].class }, (Object) fieldName);
        invoke(dataGridMeta, "setFieldType", new Class<?>[] { String[].class }, (Object) fieldType);
        invoke(dataGridMeta, "setFieldFormat", new Class<?>[] { String[].class }, (Object) fieldFormat);
        invoke(dataGridMeta, "setFieldLength", new Class<?>[] { int[].class }, (Object) fieldLength);
        invoke(dataGridMeta, "setFieldPrecision", new Class<?>[] { int[].class }, (Object) fieldPrecision);
        invoke(dataGridMeta, "setCurrency", new Class<?>[] { String[].class }, (Object) currency);
        invoke(dataGridMeta, "setDecimal", new Class<?>[] { String[].class }, (Object) decimal);
        invoke(dataGridMeta, "setGroup", new Class<?>[] { String[].class }, (Object) group);
        invoke(dataGridMeta, "setEmptyString", new Class<?>[] { boolean[].class }, (Object) setEmptyString);
        invoke(dataGridMeta, "setSecret", new Class<?>[] { boolean[].class }, (Object) secret);

        List<List<String>> dataLines = new ArrayList<>();
        if (rows != null) {
            for (Object[] row : rows) {
                List<String> line = new ArrayList<>(nrFields);
                for (int c = 0; c < nrFields; c++) {
                    line.add(formatCellValue(rowMeta.getValueMeta(c), effectiveMetas[c], row, c));
                }
                dataLines.add(line);
            }
        }
        invoke(dataGridMeta, "setDataLines", new Class<?>[] { List.class }, dataLines);
    }

    private static String resolveDataGridTypeName(ValueMetaInterface meta) {
        int type = meta.getType();
        if (type == ValueMetaInterface.TYPE_NONE
                || type == ValueMetaInterface.TYPE_SERIALIZABLE
                || type == ValueMetaInterface.TYPE_BINARY) {
            return ValueMetaInterface.typeCodes[ValueMetaInterface.TYPE_STRING];
        }
        String desc = meta.getTypeDesc();
        return desc != null && !desc.isEmpty() ? desc : ValueMetaInterface.typeCodes[ValueMetaInterface.TYPE_STRING];
    }

    private static String formatCellValue(ValueMetaInterface rawMeta, ValueMetaInterface effMeta, Object[] row, int col) {
        if (row == null || col >= row.length || row[col] == null) {
            return null;
        }
        try {
            Object val = row[col];
            if (rawMeta.isStorageBinaryString() && val instanceof byte[]) {
                val = rawMeta.convertBinaryStringToNativeType((byte[]) val);
            }
            if (val == null) {
                return null;
            }
            int type = effMeta.getType();
            if (type == ValueMetaInterface.TYPE_NUMBER) {
                Double d = effMeta.getNumber(val);
                return d != null ? Double.toString(d) : null;
            }
            if (type == ValueMetaInterface.TYPE_BIGNUMBER) {
                BigDecimal bd = effMeta.getBigNumber(val);
                return bd != null ? bd.toPlainString() : null;
            }
            if (type == ValueMetaInterface.TYPE_INTEGER) {
                Long l = effMeta.getInteger(val);
                return l != null ? Long.toString(l) : null;
            }
            if (type == ValueMetaInterface.TYPE_DATE) {
                Date dt = effMeta.getDate(val);
                return dt != null ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(dt) : null;
            }
            return effMeta.getString(val);
        } catch (Exception e) {
            return String.valueOf(row[col]);
        }
    }

    private static String buildUniqueStepName(WorkflowMeta workflowMeta, String baseName) {
        if (workflowMeta.findStep(baseName) == null) {
            return baseName;
        }
        int idx = 2;
        while (workflowMeta.findStep(baseName + " " + idx) != null) {
            idx++;
        }
        return baseName + " " + idx;
    }

    private static com.automationedge.ps.core.gui.Point findNonOverlappingLocation(WorkflowMeta workflowMeta, int startX, int startY) {
        int x = startX;
        int y = startY;
        for (int attempt = 0; attempt < 20; attempt++) {
            boolean occupied = false;
            for (StepMeta existing : workflowMeta.getSteps()) {
                com.automationedge.ps.core.gui.Point p = existing.getLocation();
                if (p != null && Math.abs(p.x - x) < 35 && Math.abs(p.y - y) < 35) {
                    occupied = true;
                    break;
                }
            }
            if (!occupied) {
                break;
            }
            y += 60;
        }
        return new com.automationedge.ps.core.gui.Point(x, y);
    }

    private static Object invoke(Object target, String methodName, Class<?>[] paramTypes, Object... args) throws Exception {
        Method m = target.getClass().getMethod(methodName, paramTypes);
        return m.invoke(target, args);
    }

    private static String nonNull(String s) {
        return s != null ? s : "";
    }

    private static void showInfo(Shell shell, String title, String msg) {
        showBox(shell, SWT.ICON_INFORMATION | SWT.OK, title, msg);
    }

    private static void showError(Shell shell, String title, String msg) {
        showBox(shell, SWT.ICON_ERROR | SWT.OK, title, msg);
    }

    private static void showBox(Shell shell, int style, String title, String msg) {
        if (shell == null || shell.isDisposed()) {
            return;
        }
        MessageBox mb = new MessageBox(shell, style);
        mb.setText(title);
        mb.setMessage(msg);
        mb.open();
    }
}
