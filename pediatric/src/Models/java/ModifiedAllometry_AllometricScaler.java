package Models.java;

import com.ms4systems.devs.core.model.impl.AtomicModelImpl;
import com.ms4systems.devs.core.message.Port;
import java.io.Serializable;
import com.ms4systems.devs.extensions.PhaseBased;
import com.ms4systems.devs.extensions.ProvidesTooltip;
import com.ms4systems.devs.extensions.StateVariableBased;

public class ModifiedAllometry_AllometricScaler extends AtomicModelImpl implements PhaseBased, StateVariableBased, ProvidesTooltip { 
	private static final long serialVersionUID = 1L;

	public final Port<? extends Serializable> inPatientData= addInputPort("inPatientData",Serializable.class);
	public final Port<? extends Serializable> inRefParams= addInputPort("inRefParams",Serializable.class);
	public final Port<? extends Serializable> outScaledVd= addOutputPort("outScaledVd",Serializable.class);
	public final Port<? extends Serializable> outScaledCL= addOutputPort("outScaledCL",Serializable.class);
	public ModifiedAllometry_AllometricScaler(){
		this("ModifiedAllometry_AllometricScaler");
	}
	public ModifiedAllometry_AllometricScaler(String nm) {
		super(nm);
	}
	public String getTooltip() {
		return null;
	}
	public String[] getStateVariableNames() {
		return  new String[]{};
	}
	public Object[] getStateVariableValues() {
		return null;
	}
	public Class<?>[] getStateVariableTypes() {
		return new Class<?>[0];
	}
	public void setStateVariableValue(int index, Object value) {}
	public String[] getPhaseNames() {
		return  new String[]{};
	}
	public String getPhase() {
		return null;
	}
	public boolean phaseIs(String phase) {
		return false;
	}
}