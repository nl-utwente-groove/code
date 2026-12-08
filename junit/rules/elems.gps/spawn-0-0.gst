<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<gxl xmlns="http://www.gupro.de/GXL/gxl-1.0.dtd">
    <graph role="graph" edgeids="false" edgemode="directed" id="spawn-0-0">
        <attr name="$version">
            <string>curly</string>
        </attr>
        <node id="b">
            <attr name="layout">
                <string>80 80 60 30</string>
            </attr>
        </node>
        <node id="c0">
            <attr name="layout">
                <string>300 80 60 30</string>
            </attr>
        </node>
        <node id="c1">
            <attr name="layout">
                <string>520 80 60 30</string>
            </attr>
        </node>
        <node id="c2">
            <attr name="layout">
                <string>740 80 60 30</string>
            </attr>
        </node>
        <edge from="b" to="b">
            <attr name="label">
                <string>type:Buf</string>
            </attr>
        </edge>
        <edge from="b" to="b">
            <attr name="label">
                <string>let:xs = [4, 4, 7]</string>
            </attr>
        </edge>
        <edge from="c0" to="c0">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c0" to="c0">
            <attr name="label">
                <string>let:v = 4</string>
            </attr>
        </edge>
        <edge from="c1" to="c1">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c1" to="c1">
            <attr name="label">
                <string>let:v = 4</string>
            </attr>
        </edge>
        <edge from="c2" to="c2">
            <attr name="label">
                <string>type:Cell</string>
            </attr>
        </edge>
        <edge from="c2" to="c2">
            <attr name="label">
                <string>let:v = 7</string>
            </attr>
        </edge>
    </graph>
</gxl>
