package sst.stefano.data;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WordTest {

    @Test
    void compareToOrdersByStraightThenSuccessRate() {
        Word lowerStraight = new Word("faible=debole/10/8/2/1");
        Word higherStraight = new Word("fort=forte/10/8/2/3");
        Word lowerRate = new Word("bas=basso/10/8/2/3");
        Word higherRate = new Word("haut=alto/10/2/8/3");
        Word equal = new Word("haut=alto/10/2/8/3");

        assertTrue(lowerStraight.compareTo(higherStraight) < 0);
        assertTrue(higherStraight.compareTo(lowerStraight) > 0);
        assertTrue(lowerRate.compareTo(higherRate) < 0);
        assertTrue(higherRate.compareTo(lowerRate) > 0);
        assertEquals(0, higherRate.compareTo(equal));
    }

    @Test
    void compareToUsesRemainingStatisticsAsDeterministicTieBreakers() {
        Word fewerSuccesses = new Word("alpha=uno/10/8/2/3");
        Word moreSuccesses = new Word("bravo=due/10/2/8/3");

        assertTrue(fewerSuccesses.compareTo(moreSuccesses) < 0);
        assertTrue(moreSuccesses.compareTo(fewerSuccesses) > 0);

        Word fewerFailures = new Word("one=uno/6/1/5/3");
        Word moreFailures = new Word("two=due/6/3/3/3");

        assertTrue(fewerFailures.getStat() != moreFailures.getStat());
        assertTrue(fewerFailures.compareTo(moreFailures) > 0);
        assertTrue(moreFailures.compareTo(fewerFailures) < 0);
    }
}
