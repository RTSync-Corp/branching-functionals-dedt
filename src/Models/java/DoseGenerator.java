package Models.java;

import com.ms4systems.devs.core.message.MessageBag;
import com.ms4systems.devs.core.message.Port;
import com.ms4systems.devs.core.message.impl.MessageBagImpl;
import com.ms4systems.devs.core.model.impl.AtomicModelImpl;
import com.ms4systems.devs.extensions.PhaseBased;

class DoseGenerator extends AtomicModelImpl implements PhaseBased {

    public String phase = "send";
    public Double sigma = 0.0;

    public final Port<Double> outDose =
        addOutputPort("dose", Double.class);

    private final double dose;

    public DoseGenerator(String name, double dose) {
        super(name );
        this.dose = dose;
    }

    @Override
    public void initialize() {
        phase = "send";
        sigma = 0.0;
    }

    @Override
    public void internalTransition() {
        phase = "done";
        sigma = Double.POSITIVE_INFINITY;
    }

    @Override
    public void externalTransition(double e, MessageBag input) {
        sigma -= e;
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
        if (phaseIs("send")) {
            out.add(outDose, dose);
        }
        return out;
    }

    public boolean phaseIs(String p) { return phase.equals(p); }

    @Override
    public String getPhase() { return phase; }

    @Override
    public String[] getPhaseNames() {
        return new String[]{"send", "done"};
    }
}
