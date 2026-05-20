package com.waterdist.ui;

public enum ToolMode {
    SELECT                   ("Select / Move",      "Select and drag nodes"),
    ADD_RESERVOIR            ("Add Reservoir",       "Click canvas to place a reservoir"),
    ADD_JUNCTION             ("Add Junction",        "Click canvas to place a junction"),
    ADD_CONSUMER_RESIDENTIAL ("Add House",           "Click canvas to place a residential consumer"),
    ADD_CONSUMER_INDUSTRIAL  ("Add Factory",         "Click canvas to place an industrial consumer"),
    ADD_CONSUMER_COMMERCIAL  ("Add Commercial",      "Click canvas to place a commercial consumer"),
    ADD_PIPE                 ("Add Pipe",            "Click source node, then target node"),
    DELETE                   ("Delete",              "Click a node or pipe to remove it"),
    EMERGENCY                ("Emergency",           "Click a pipe to mark it as failed — alternative routes are shown automatically");

    public final String label;
    public final String hint;

    ToolMode(String label, String hint) {
        this.label = label;
        this.hint  = hint;
    }
}
