<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="spawn-0-0">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="c1">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <node id="c2">
            <attr name="layout">
                <string>340 80 60 30</string>
            </attr>
        </node>
        <node id="b1">
            <attr name="layout">
                <string>600 80 60 30</string>
            </attr>
        </node>
        <node id="b2">
            <attr name="layout">
                <string>80 280 60 30</string>
            </attr>
        </node>
        <edge from="c1" to="c1">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c1" to="c1">
            <attr name="label">
                <string>let:v = 1</string>
            </attr>
        </edge>
        <edge from="c2" to="c2">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c2" to="c2">
            <attr name="label">
                <string>let:v = 3</string>
            </attr>
        </edge>
        <edge from="b1" to="b1">
            <attr name="label">
                <string>type:Buf</string>
            </attr>
        </edge>
        <edge from="b1" to="b1">
            <attr name="label">
                <string>let:xs = [1, 2]</string>
            </attr>
        </edge>
        <edge from="b2" to="b2">
            <attr name="label">
                <string>type:Buf</string>
            </attr>
        </edge>
        <edge from="b2" to="b2">
            <attr name="label">
                <string>let:xs = [3, 6]</string>
            </attr>
        </edge>
    </graph>
</gxl>
