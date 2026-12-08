import com.automationedge.ps.core.KettleEnvironment;
import com.automationedge.ps.core.Props;
import com.automationedge.ps.core.extension.ExtensionPointInterface;
import com.automationedge.ps.core.extension.ExtensionPointMap;
import com.automationedge.ps.core.plugins.PluginInterface;
import com.automationedge.ps.core.plugins.PluginRegistry;
import com.automationedge.ps.core.plugins.StepPluginType;
import com.automationedge.ps.core.row.RowMeta;
import com.automationedge.ps.core.row.RowMetaInterface;
import com.automationedge.ps.core.row.ValueMetaInterface;
import com.automationedge.ps.core.row.value.ValueMetaBigNumber;
import com.automationedge.ps.core.row.value.ValueMetaBoolean;
import com.automationedge.ps.core.row.value.ValueMetaDate;
import com.automationedge.ps.core.row.value.ValueMetaInteger;
import com.automationedge.ps.core.row.value.ValueMetaNumber;
import com.automationedge.ps.core.row.value.ValueMetaString;
import com.automationedge.ps.plugins.pindata.PinDataService;
import com.automationedge.ps.workflow.Workflow;
import com.automationedge.ps.workflow.WorkflowMeta;
import com.automationedge.ps.workflow.step.RowAdapter;
import com.automationedge.ps.workflow.step.StepInterface;
import com.automationedge.ps.workflow.step.StepMeta;
import com.automationedge.ps.workflow.step.StepMetaInterface;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class PinDataSmokeTest {

    public static void main(String[] args) throws Exception {
        KettleEnvironment.init();
        if (!Props.isInitialized()) {
            Props.init(0);
        }

        // 1. Verify ExtensionPoints were discovered from psplugins/AE-PinData/ae-pin-data.jar
        ExtensionPointMap epMap = ExtensionPointMap.getInstance();
        Map<String, ExtensionPointInterface> previewEps = epMap.get("WorkflowPreviewCreated");
        Map<String, ExtensionPointInterface> menuEps = epMap.get("WorkflowStepRightClick");

        if (previewEps == null || !previewEps.containsKey("PinDataPreviewToolbar")) {
            throw new AssertionError("PinDataPreviewToolbar not registered under WorkflowPreviewCreated: " + previewEps);
        }
        if (menuEps == null || !menuEps.containsKey("PinDataStepContextMenu")) {
            throw new AssertionError("PinDataStepContextMenu not registered under WorkflowStepRightClick: " + menuEps);
        }
        System.out.println("PASS: ExtensionPoints discovered and instantiated: WorkflowPreviewCreated + WorkflowStepRightClick");

        // 2. Verify DataGrid population & real Workflow execution round-trip
        RowMeta inputMeta = new RowMeta();
        inputMeta.addValueMeta(new ValueMetaString("nome"));
        inputMeta.addValueMeta(new ValueMetaInteger("idade"));
        ValueMetaNumber numMeta = new ValueMetaNumber("valor");
        numMeta.setLength(10, 2);
        inputMeta.addValueMeta(numMeta);
        inputMeta.addValueMeta(new ValueMetaBigNumber("grande"));
        ValueMetaDate dateMeta = new ValueMetaDate("data");
        dateMeta.setConversionMask("yyyy-MM-dd HH:mm:ss");
        inputMeta.addValueMeta(dateMeta);
        inputMeta.addValueMeta(new ValueMetaBoolean("ativo"));

        Date sampleDate = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2026-12-08 10:15:30");
        List<Object[]> inputRows = new ArrayList<>();
        inputRows.add(new Object[] { "Alice", 30L, 123.45, new BigDecimal("9876543210.12"), sampleDate, Boolean.TRUE });
        inputRows.add(new Object[] { null, null, null, null, null, Boolean.FALSE });

        StepMetaInterface dgMeta = PinDataService.createPopulatedDataGridMeta(inputMeta, inputRows);
        if (dgMeta == null) {
            throw new AssertionError("createPopulatedDataGridMeta returned null");
        }

        PluginInterface dgPlugin = PluginRegistry.getInstance().findPluginWithId(StepPluginType.class, "DataGrid");
        StepMeta dgStep = new StepMeta(dgPlugin.getIds()[0], "Pinned - Test", dgMeta);
        dgStep.setDraw(true);

        WorkflowMeta wfMeta = new WorkflowMeta();
        wfMeta.setName("PinDataSmokeTest");
        wfMeta.setFilename("D:\\PROJETOS\\AE_FIXA_DADOS\\ae-pin-data\\build\\test.psw");
        wfMeta.addStep(dgStep);

        String stepXml = dgMeta.getXML();
        if (!stepXml.contains("Alice") || !stepXml.contains("9876543210.12")) {
            throw new AssertionError("Generated DataGrid XML missing expected content: " + stepXml);
        }

        Workflow wf = new Workflow(wfMeta);
        wf.prepareExecution(null);
        List<Object[]> outputRows = new ArrayList<>();
        final RowMetaInterface[] outMetaHolder = new RowMetaInterface[1];
        StepInterface step = wf.findRunThread("Pinned - Test");
        step.addRowListener(new RowAdapter() {
            @Override
            public void rowWrittenEvent(RowMetaInterface rowMeta, Object[] row) {
                outMetaHolder[0] = rowMeta;
                outputRows.add(row);
            }
        });
        wf.startThreads();
        wf.waitUntilFinished();

        if (wf.getErrors() != 0) {
            throw new AssertionError("Workflow finished with errors: " + wf.getErrors());
        }
        if (outputRows.size() != 2) {
            throw new AssertionError("Expected 2 output rows, got " + outputRows.size());
        }
        Object[] r0 = outputRows.get(0);
        Object[] r1 = outputRows.get(1);
        if (!"Alice".equals(r0[0]) || !Long.valueOf(30L).equals(r0[1])
                || Math.abs(((Double) r0[2]) - 123.45) > 0.0001
                || new BigDecimal("9876543210.12").compareTo((BigDecimal) r0[3]) != 0
                || !sampleDate.equals(r0[4])
                || !Boolean.TRUE.equals(r0[5])) {
            throw new AssertionError("Row 0 mismatch: " + java.util.Arrays.toString(r0));
        }
        if (r1[0] != null || r1[1] != null || r1[2] != null || r1[3] != null || r1[4] != null || !Boolean.FALSE.equals(r1[5])) {
            throw new AssertionError("Row 1 null/boolean mismatch: " + java.util.Arrays.toString(r1));
        }

        System.out.println("PASS: DataGrid round-trip execution verified (6 types + nulls)");
        System.exit(0);
    }
}
