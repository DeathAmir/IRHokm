package ir.deathamir.hokm;

import java.util.*;

public class MatchTest {
    public static void main(String[] args) {
        for(int i=0;i<200;i++){
            Match m=new Match();
            m.deal();
            Set<Integer> deck=new HashSet<>();
            for(List<Integer> hand:m.hands)deck.addAll(hand);
            if(deck.size()!=52||m.hand.size()!=5)throw new AssertionError();
            while(m.win<0){
                int c=m.bot();
                if(m.turn==0&&!m.allowed.contains(c))throw new AssertionError();
                m.play(c);
                if(m.step>700)throw new AssertionError();
            }
            if(m.score[m.win]<7)throw new AssertionError();
        }
        System.out.println("200 complete matches passed");
    }
}
