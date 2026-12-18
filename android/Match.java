package ir.deathamir.hokm;

import java.util.*;

final class Match {
    int king, turn, me, trump=-1, win=-1, step, chip;
    int[] score={0,0}, tricks={0,0}, faces={0,1,2,3};
    String[] names={"شما","سام","آوا","بهرام"};
    String room="";
    boolean waiting, host;
    List<List<Integer>> hands=new ArrayList<>();
    List<Integer> hand=new ArrayList<>(), allowed=new ArrayList<>();
    List<int[]> pile=new ArrayList<>(), last=new ArrayList<>();

    void deal(){
        ArrayList<Integer> deck=new ArrayList<>();
        for(int i=0;i<52;i++)deck.add(i);
        Collections.shuffle(deck);
        hands.clear();
        for(int i=0;i<4;i++)hands.add(new ArrayList<>(deck.subList(i*13,i*13+13)));
        turn=king;
        trump=-1;
        tricks=new int[2];
        pile.clear();
        last.clear();
        refresh();
    }
    List<Integer> legal(){
        if(trump<0)return Arrays.asList(0,1,2,3);
        List<Integer> h=hands.get(turn);
        List<Integer> follow=new ArrayList<>();
        if(!pile.isEmpty())for(int c:h)if(c/13==pile.get(0)[1]/13)follow.add(c);
        return follow.isEmpty()?h:follow;
    }
    void refresh(){
        hand=new ArrayList<>(hands.get(0));
        if(trump<0)hand=new ArrayList<>(hand.subList(0,king==0?5:0));
        Collections.sort(hand);
        allowed=turn==0&&win<0?legal():Collections.emptyList();
    }
    int power(int c){
        return c%13+(c/13==trump?30:c/13==pile.get(0)[1]/13?15:0);
    }
    int[] best(){
        int[] high=pile.get(0);
        for(int[] p:pile)if(power(p[1])>power(high[1]))high=p;
        return high;
    }
    int bot(){
        if(trump<0){
            int[] weight=new int[4];
            for(int c:hands.get(turn).subList(0,5))weight[c/13]+=15+c%13;
            int k=0;
            for(int i=1;i<4;i++)if(weight[i]>weight[k])k=i;
            return k;
        }
        int cheap=-1, take=-1;
        for(int c:legal()){
            if(cheap<0||cost(c)<cost(cheap))cheap=c;
            if(!pile.isEmpty()&&best()[0]%2!=turn%2&&power(c)>power(best()[1])
                &&(take<0||cost(c)<cost(take)))take=c;
            if(pile.isEmpty()&&c%13==12&&c/13!=trump)return c;
        }
        return take<0?cheap:take;
    }
    int cost(int c){return c%13+(c/13==trump?15:0);}
    void play(int c){
        if(win>=0||!legal().contains(c))throw new IllegalArgumentException();
        step++;
        last.clear();
        if(trump<0)trump=c;
        else{
            hands.get(turn).remove(Integer.valueOf(c));
            pile.add(new int[]{turn,c});
            turn=(turn+1)%4;
            if(pile.size()==4){
                turn=best()[0];
                last=pile;
                pile=new ArrayList<>();
                int team=turn%2;
                if(++tricks[team]==7){
                    score[team]+=tricks[1-team]>0?1:king%2==team?2:3;
                    if(score[team]>=7)win=team;
                    else{
                        if(king%2!=team)king=(king+1)%4;
                        deal();
                    }
                }
            }
        }
        refresh();
    }
}
