package Models.java;

import com.ms4systems.devs.core.message.*;
import com.ms4systems.devs.core.message.impl.MessageBagImpl;
import com.ms4systems.devs.core.model.impl.AtomicModelImpl;
import com.ms4systems.devs.extensions.PhaseBased;
import com.ms4systems.devs.core.simulation.Simulator;
class PKDecay extends AtomicModelImpl implements PhaseBased {

    public String phase = "idle";
    public Double sigma = Double.POSITIVE_INFINITY;

    public final Port<Double> inDose =
        addInputPort("dose", Double.class);

    public final Port<Double> outConc =
        addOutputPort("conc", Double.class);

    private double C = 0.0;
    private final double k;
    private final double V;
    private final double dt;

    public PKDecay(String name,double k,double V, double dt) {
        super(name);
        this.k = k;
        this.V = V;
        this.dt = dt;
    }

    @Override
    public void initialize() {
        phase = "idle";
        sigma = Double.POSITIVE_INFINITY;
        C = 0.0;
    }

    @Override
    public void internalTransition() {
        if (phaseIs("decaying")) {
            C = C * Math.exp(-k * dt);

            if (C <= 0.1) {
                phase = "done";
                sigma = Double.POSITIVE_INFINITY;
            } else {
                sigma = dt;
            }
        }
    }

    @Override
    public void externalTransition(double e, MessageBag input) {
        sigma -= e;

        if (input.hasMessages(inDose)) {
            Double dose = inDose.getMessages(input).get(0).getData();
            C += dose/V;
            phase = "decaying";
            sigma = dt;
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
        if (phaseIs("decaying")) {
            out.add(outConc, C*dt);
        }
        return out;
    }

    public boolean phaseIs(String p) { return phase.equals(p); }

    @Override
    public String getPhase() { return phase; }

    @Override
    public String[] getPhaseNames() {
        return new String[]{"idle", "decaying", "done"};
    }
}

