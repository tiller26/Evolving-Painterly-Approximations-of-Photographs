package src.evolution;

import src.model.Individual;
import src.model.Population;

public interface SelectionStrategy {
	
	public Individual select(Population population);
}
