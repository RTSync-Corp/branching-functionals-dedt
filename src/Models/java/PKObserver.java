package Models.java;


import com.ms4systems.devs.core.message.MessageBag;
import com.ms4systems.devs.core.message.Port;
import com.ms4systems.devs.core.message.impl.MessageBagImpl;
import com.ms4systems.devs.core.model.impl.AtomicModelImpl;
import com.ms4systems.devs.extensions.PhaseBased;

class PKObserver extends AtomicModelImpl implements PhaseBased {

    public String phase = "observing";
    public Double sigma = Double.POSITIVE_INFINITY;

    public final Port<Double> inConc =
        addInputPort("conc", Double.class);

    public final Port<Double> outConcAccum =
        addOutputPort("concAccum", Double.class);

    private double accumC = 0.0;
    private double AUC = 0.0;

    public PKObserver(String name,double AUC ) {
        super(name);
        this.AUC = AUC;
    }

    @Override
    public void initialize() {
        phase = "observing";
        sigma = Double.POSITIVE_INFINITY;
        accumC = 0.0;
    }

    @Override
    public void internalTransition() {
        // no internal events
    	if (phaseIs("report"))
    		holdIn("observing",Double.POSITIVE_INFINITY);
    }

    @Override
    public void externalTransition(double e, MessageBag input) {
        sigma -= e;

        if (input.hasMessages(inConc)) {
            Double C = inConc.getMessages(input).get(0).getData();
            accumC += C;  // accumulate concentration
            holdIn("report", 0.0);
        }
    }

    @Override
    public void confluentTransition(MessageBag input) {
        internalTransition();
        externalTransition(0.0, input);
    }

    @Override
    public Double getTimeAdvance() { return sigma; }

    @Override
    public MessageBag getOutput() {
        MessageBag out = new MessageBagImpl();
        if (phaseIs("report")) {
            out.add(outConcAccum, accumC/AUC);
        }
        return out;
    }

  
    public void holdIn(String p, double s) {
        phase = p;
        sigma = s;
    }

    public boolean phaseIs(String p) { return phase.equals(p); }

    @Override
    public String getPhase() { return phase; }

    @Override
    public String[] getPhaseNames() {
        return new String[]{"observing", "report"};
    }
}
