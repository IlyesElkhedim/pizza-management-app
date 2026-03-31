package tiw.is.observer;

import tiw.is.context.Context;

public interface Observer {

    void notify(Context context, String name);
}
