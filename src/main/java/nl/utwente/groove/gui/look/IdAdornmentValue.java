/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id: AdornmentValue.java 6072 2021-07-14 18:23:50Z rensink $
 */
package nl.utwente.groove.gui.look;

import nl.utwente.groove.grammar.aspect.AspectKind.Category;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.gui.view.AspectViewEdge;
import nl.utwente.groove.gui.view.AspectViewVertex;

/**
 * Strategy for computing the internal identity adornment for a given ViewVertex
 * @author Arend Rensink
 * @version $Revision$
 */
public class IdAdornmentValue extends AspectValue<String> {
    @Override
    protected String getForVertex(AspectViewVertex vertex) {
        String result = null;
        var canvas = vertex.getCanvas();
        assert canvas != null; // adornments are only computed for displayed cells
        var controller = canvas.getController();
        if (controller.isShowNodeIdentities()) {
            var role = controller.getGraphRole();
            var node = vertex.getNode();
            if (role == GraphRole.RULE && (!node.hasId() || !node.has(Category.SORT))
                || role == GraphRole.HOST && !node.has(Category.SORT)) {
                result = node.toString();
            }
        }
        return result;
    }

    @Override
    protected String getForEdge(AspectViewEdge edge) {
        return null;
    }
}
