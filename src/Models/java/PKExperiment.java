package Models.java;

import com.ms4systems.devs.core.message.MessageBag;
import com.ms4systems.devs.core.message.Port;
import com.ms4systems.devs.core.message.impl.MessageBagImpl;
import com.ms4systems.devs.core.model.impl.AtomicModelImpl;
import com.ms4systems.devs.core.model.impl.CoupledModelImpl;
import com.ms4systems.devs.core.simulation.Simulation;
import com.ms4systems.devs.events.SimulationEvent;
import com.ms4systems.devs.extensions.PhaseBased;
import com.ms4systems.devs.helpers.impl.SimulationOptionsImpl;
import com.ms4systems.devs.simviewer.standalone.SimViewer;

public class PKExperiment extends CoupledModelImpl {
    public final Port<Double> outConcAccum =
            addOutputPort("concAccum", Double.class);
    public PKExperiment(double CL, double V, double C0, double dt) {
        super("PKExperiment");

        double k = CL / V; 
        double Cmax = C0;
        double dose = C0* V;  // since C0 = Dose / V, Dose = C0 * V
        double AUC = dose/CL;
        
        DoseGenerator gen = new DoseGenerator("DoseGen", dose);
        PKDecay pk = new PKDecay("PK",  k, V, dt);
        PKObserver obs = new PKObserver("Observer",AUC);

        addChildModel(gen);
        addChildModel(pk);
        addChildModel(obs);

        addCoupling(gen.outDose, pk.inDose);
        addCoupling(pk.outConc, obs.inConc);
        addCoupling(obs.outConcAccum,this.outConcAccum);
    }

    public static void main(String[] args) {
        double CL = 5.0;
        double V  = 20.0;
        double C0 = 10.0;
        double dt = .1;

        PKExperiment model = new PKExperiment(CL, V, C0, dt);

        SimulationOptionsImpl options = new SimulationOptionsImpl(args, true);
      //  options.setDisableViewer(true);

        if (options.isDisableViewer()) {
            Simulation sim =
                new com.ms4systems.devs.core.simulation.impl.SimulationImpl(
                    "PK Simulation", model, options);
            sim.startSimulation(0);
            sim.simulateIterations(Long.MAX_VALUE);
        }
        else {
            SimViewer viewer = new SimViewer();
            viewer.open(model, options);
        }
    }
}
