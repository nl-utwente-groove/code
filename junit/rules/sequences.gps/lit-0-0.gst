<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="lit-0-0">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="b">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <node id="v">
            <attr name="layout">
                <string>300 80 60 30</string>
            </attr>
        </node>
        <edge from="b" to="b">
            <attr name="label">
                <string>type:Buf</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:n = 0</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>flag:hit</string>
            </attr>
        </edge>
        <edge from="v" to="v">
            <attr name="label">
                <string>intseq:[1,2]</string>
            </attr>
        </edge>
        <edge from="b" to="v">
            <attr name="label">
                <string>xs</string>
            </attr>
        </edge>
    </graph>
</gxl>
