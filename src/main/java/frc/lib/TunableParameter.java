package frc.lib;

import java.util.ArrayList;
import java.util.function.DoubleConsumer;
import org.wpilib.tunable.TunableDouble;
import org.wpilib.tunable.Tunables;

public class TunableParameter {
  private static final ArrayList<TunableParameter> parameters = new ArrayList<>();

  private final TunableDouble tunable;
  private double lastValue;
  private final DoubleConsumer callback;

  public TunableParameter(String name, double initialValue, DoubleConsumer callback) {
    // Shows up on the dashboard at /Tunables/<name>
    this.tunable = Tunables.addDouble(name, initialValue);
    this.lastValue = initialValue;
    this.callback = callback;

    parameters.add(this);
  }

  private void fetch() {
    double value = tunable.get();
    if (value != lastValue) {
      lastValue = value;
      callback.accept(value);
    }
  }

  public static void updateAll() {
    for (TunableParameter parameter : parameters) parameter.fetch();
  }
}
