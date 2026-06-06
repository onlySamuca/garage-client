package bernadellius.daas.garage.client;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import bernadellius.daas.garage.domain.Vehicle;
import bernadellius.daas.garage.domain.VehicleStatus;
import bernadellius.daas.garage.repository.VehicleRepository;
import bernadellius.daas.foundation.data.AbstractDataProvider;
import bernadellius.daas.foundation.data.Range;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Vehicle client class.
 *
 * @since 0.1.0
 */
// FIXME: This class should call the garage-service package instead of using the repository directly.
@ApplicationScoped
public final class VehicleClient extends AbstractDataProvider<Vehicle, String>
{
    @Inject
    VehicleRepository vehicleRepository;
    
    @ConfigProperty(name = "app.id")
	String appId;

    public VehicleClient()
    {
        super();
    }

    @Override
    public Optional<Vehicle> fetch(String id)
    {
        return vehicleRepository.fetch(id);
    }

    @Override
    public Vehicle create(Vehicle domain)
    {
    	checkActive();

        var now = ZonedDateTime.now();

        var vehicle = Vehicle

                .builder()

                .from(domain) // Copy constructor

                .withId(UUID.randomUUID().toString()) // FIXME: Should use foundation's GenId with uuid type 7.
                .withStatus(VehicleStatus.ACTIVE)
                .withCreatedAt(now)
                .withCreatedByApplicationId(appId) 
                .withLastModifiedAt(null)
                .withLastModifiedByApplicationId(null)

                .build();

        return vehicleRepository.create(vehicle);
    }
    
    @Override
    public Vehicle save(Vehicle domain)
    {
        var now = ZonedDateTime.now();

        var vehicle = Vehicle
                .builder()

                .from(domain)

                // FIXME: create* info have to be preserved

                .withLastModifiedAt(now)

                .build();

        var result = vehicleRepository.create(vehicle); // FIXME: should call repository.save method

        return result;
    }

    @Override
    public List<Vehicle> list(Range range)
    {
        return vehicleRepository.list(range);
    }
    
    @Override
    public List<Vehicle> find(Vehicle example, Range range)
    {
    	checkActive();
    	
    	return vehicleRepository.find(example, range);
    }
    
    @Override
    public long count()
    {
        checkActive();

        return vehicleRepository.count();
    }

    @Override
    public long count(Vehicle example)
    {
        checkActive();
        
        return vehicleRepository.count(example);
    }
    
    @Override
    public void delete(String id)
    {
        checkActive();

        vehicleRepository.delete(id);
    }
}