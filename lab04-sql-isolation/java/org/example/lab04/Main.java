package org.example.lab04;

public class Main {

    public static void main(String[] args) throws Exception {
        Db.waitForDb();
        new DirtyReadDemo().run();
        new NonRepeatableReadDemo().run();
        new PhantomReadDemo().run();
        new LostUpdateDemo().run();
    }
}
