package org.example.composite;

import org.example.models.Resource;
import java.util.ArrayList;

public interface CampusComponent {

    void display();

    // Leaf
    class ResourceItem implements CampusComponent {

        private Resource resource;

        public ResourceItem(Resource resource) {
            this.resource = resource;
        }

        public void display() {
            System.out.println(resource.getName());
        }
    }

    // Composite
    class ResourceGroup implements CampusComponent {

        private String name;

        private ArrayList<CampusComponent> items =
                new ArrayList<>();

        public ResourceGroup(String name) {
            this.name = name;
        }

        public void add(CampusComponent item) {
            items.add(item);
        }

        public void display() {

            System.out.println(name);

            for (CampusComponent item : items) {
                item.display();
            }
        }
    }
}
